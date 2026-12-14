package fr.comparateur.collecte.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import fr.comparateur.bancessai.client.StockageBancEssai;
import fr.comparateur.bancessai.config.BancEssaiProperties;
import fr.comparateur.bancessai.service.BancEssaiService;
import fr.comparateur.candidat.persistance.CandidatRepository;
import fr.comparateur.collecte.client.ClientHttp;
import fr.comparateur.collecte.client.TelechargementException;
import fr.comparateur.collecte.config.CollecteProperties;
import fr.comparateur.collecte.config.RegistreSources;
import fr.comparateur.collecte.config.RegistreSources.CandidatRegistre;
import fr.comparateur.collecte.config.RegistreSources.SourceRegistre;
import fr.comparateur.collecte.domaine.ResultatCollecte;
import fr.comparateur.collecte.domaine.StatutCollecte;
import fr.comparateur.collecte.persistance.CollecteRepository;
import fr.comparateur.extraction.persistance.ExtractionRepository;
import fr.comparateur.extraction.service.ExtractionService;
import fr.comparateur.extraction.service.VerificateurCitations;
import fr.comparateur.llm.service.CalculateurCout;
import fr.comparateur.source.domaine.OrigineVersion;
import fr.comparateur.source.domaine.TypeDocument;
import fr.comparateur.source.persistance.SourceRepository;
import fr.comparateur.source.persistance.VersionSourceRepository;
import fr.comparateur.support.BaseDeDonneesDeTest;
import fr.comparateur.support.DonneesDeTest;

import tools.jackson.databind.json.JsonMapper;

/** Le collecteur de bout en bout, avec un faux web (aucune requête réseau) et un LLM simulé. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(BaseDeDonneesDeTest.class)
class CollecteServiceTest {

    private static final String URL = "https://parti-fictif.example/programme";

    @TempDir
    Path dossier;

    @Autowired CandidatRepository candidats;
    @Autowired SourceRepository sources;
    @Autowired VersionSourceRepository versions;
    @Autowired ExtractionRepository extractions;
    @Autowired CollecteRepository collectes;

    private final FauxWeb web = new FauxWeb();
    private Path programmes;

    @BeforeEach
    void preparer() throws IOException {
        programmes = Files.createDirectories(dossier.resolve("programmes"));
        web.pages.put(URL, page(DonneesDeTest.TEXTE));
    }

    @Test
    void enregistreUneVersionPuisNeRefaitRienSiLeDocumentNAPasChange() {
        CollecteService service = service((String) null);

        long collectesAvant = collectes.count();
        ResultatCollecte premiere = service.collecter(null, false).getFirst();
        ResultatCollecte seconde = service.collecter(null, false).getFirst();

        assertThat(premiere.statut()).isEqualTo(StatutCollecte.NOUVELLE_VERSION);
        assertThat(premiere.origine()).isEqualTo(OrigineVersion.TELECHARGEMENT);
        assertThat(seconde.statut()).isEqualTo(StatutCollecte.INCHANGEE);
        assertThat(seconde.versionSourceId()).isEqualTo(premiere.versionSourceId());
        // l'original est gardé comme preuve, et chaque passage est journalisé
        assertThat(versions.findById(premiere.versionSourceId()).orElseThrow().getContenuOriginal()).isNotEmpty();
        assertThat(collectes.count()).isEqualTo(collectesAvant + 2);
        assertThat(candidats.findBySlug("candidat-fictif")).isPresent();
    }

    @Test
    void detecteUnDocumentModifie() {
        CollecteService service = service((String) null);
        ResultatCollecte avant = service.collecter("candidat-fictif", false).getFirst();

        web.pages.put(URL, page(DonneesDeTest.TEXTE + "\nLes transports scolaires seront gratuits."));
        ResultatCollecte apres = service.collecter("candidat-fictif", false).getFirst();

        assertThat(apres.statut()).isEqualTo(StatutCollecte.NOUVELLE_VERSION);
        assertThat(apres.versionSourceId()).isNotEqualTo(avant.versionSourceId());
        assertThat(apres.empreinte()).isNotEqualTo(avant.empreinte());
    }

    @Test
    void extraitUneSeuleFoisParTexteModeleEtPrompt() {
        CollecteService service = service((String) null);
        long extractionsAvant = extractions.count();

        ResultatCollecte premiere = service.collecter(null, true).getFirst();
        ResultatCollecte seconde = service.collecter(null, true).getFirst();

        assertThat(premiere.extractionId()).isNotNull();
        assertThat(premiere.nbMesures()).isEqualTo(2);
        assertThat(premiere.nbCitationsVerifiees()).isEqualTo(1); // la citation inventée du LLM simulé est rejetée
        assertThat(seconde.extractionId()).isNull();
        assertThat(seconde.coutUsd()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(seconde.message()).contains("Déjà analysé");
        assertThat(extractions.count()).isEqualTo(extractionsAvant + 1);
    }

    @Test
    void respecteRobotsTxt() {
        web.robots = "User-agent: *\nDisallow: /programme\n";

        ResultatCollecte resultat = service((String) null).collecter(null, false).getFirst();

        assertThat(resultat.statut()).isEqualTo(StatutCollecte.ERREUR);
        assertThat(resultat.message()).contains("robots.txt");
        assertThat(web.telechargements).isZero();
    }

    @Test
    void utiliseLeFichierLocalQuandLeSiteBloque() throws IOException {
        web.pages.clear(); // le site renvoie une erreur
        Files.writeString(programmes.resolve("candidat-fictif.txt"), DonneesDeTest.TEXTE);

        ResultatCollecte resultat = service("candidat-fictif.txt").collecter(null, false).getFirst();

        assertThat(resultat.statut()).isEqualTo(StatutCollecte.NOUVELLE_VERSION);
        assertThat(resultat.origine()).isEqualTo(OrigineVersion.FICHIER_LOCAL);
        assertThat(resultat.message()).contains("fichier local");
    }

    @Test
    void signaleUneSourceSansUrlSansRienEnregistrer() {
        var registre = new RegistreSources(List.of(new CandidatRegistre("candidat-fictif", "Candidat A", "Parti fictif 1",
                List.of(new SourceRegistre("Programme fictif", "A_COMPLETER", TypeDocument.HTML, null, false)))));

        long sourcesAvant = sources.count();

        ResultatCollecte resultat = serviceAvec(registre).collecter(null, false).getFirst();

        assertThat(resultat.statut()).isEqualTo(StatutCollecte.ERREUR);
        assertThat(resultat.message()).contains("URL officielle");
        assertThat(sources.count()).isEqualTo(sourcesAvant);
    }

    @Test
    void suitLesChapitresDUnSommaireEtLesTraiteCommeDesSourcesDistinctes() {
        String sommaire = "https://parti-fictif.example/programme/livre/";
        web.pages.put(sommaire, html("""
                <nav><a href="/">Accueil</a><a href="/programme/commander/">Acheter le livre</a></nav>
                <main><h1>Table des matières</h1>
                  <a href="/programme/livre/introduction">Introduction</a>
                  <a href="/programme/livre/partie1/chapitre1">Chapitre 1 : Santé</a>
                  <a href="/programme/livre/partie1/chapitre1/#mesures">Chapitre 1 : Santé</a>
                </main>"""));
        web.pages.put(sommaire + "introduction", page("Introduction du programme fictif du Candidat A."));
        web.pages.put(sommaire + "partie1/chapitre1", page(DonneesDeTest.TEXTE));
        var registre = new RegistreSources(List.of(new CandidatRegistre("candidat-fictif", "Candidat A", "Parti fictif 1",
                List.of(new SourceRegistre("Livre programme fictif", sommaire, TypeDocument.HTML, null, true)))));
        CollecteService service = serviceAvec(registre);

        List<ResultatCollecte> premiere = service.collecter(null, true);
        List<ResultatCollecte> seconde = service.collecter(null, false);

        // le sommaire, puis ses deux pages (lien en double ignoré, menus ignorés)
        assertThat(premiere).extracting(ResultatCollecte::source)
                .containsExactly("Livre programme fictif", "Introduction", "Chapitre 1 : Santé");
        assertThat(premiere).extracting(ResultatCollecte::statut).containsOnly(StatutCollecte.NOUVELLE_VERSION);
        assertThat(premiere.getFirst().extractionId()).isNull(); // le sommaire n'est jamais extrait
        assertThat(premiere.get(2).extractionId()).isNotNull();
        var chapitre = sources.findByCandidatIdAndUrl(
                candidats.findBySlug("candidat-fictif").orElseThrow().getId(), sommaire + "partie1/chapitre1").orElseThrow();
        assertThat(chapitre.getParent().getUrl()).isEqualTo(sommaire); // chaque mesure pourra pointer vers son chapitre
        assertThat(seconde).extracting(ResultatCollecte::statut).containsOnly(StatutCollecte.INCHANGEE);
    }

    private static ClientHttp.Document html(String corps) {
        return new ClientHttp.Document(("<html><body>" + corps + "</body></html>").getBytes(StandardCharsets.UTF_8),
                "text/html; charset=UTF-8");
    }

    private CollecteService service(String fichierLocal) {
        return serviceAvec(new RegistreSources(List.of(new CandidatRegistre("candidat-fictif", "Candidat A", "Parti fictif 1",
                List.of(new SourceRegistre("Programme fictif", URL, TypeDocument.HTML, fichierLocal, false))))));
    }

    private CollecteService serviceAvec(RegistreSources registre) {
        var props = new BancEssaiProperties(programmes.toString(), dossier.resolve("rapports").toString(), 3);
        var catalogue = DonneesDeTest.catalogue();
        var extraction = new ExtractionService(DonneesDeTest.LLM_SIMULE, catalogue, new VerificateurCitations(),
                new CalculateurCout());
        var bancEssai = new BancEssaiService(extraction, catalogue, new CalculateurCout(),
                new StockageBancEssai(props, JsonMapper.builder().build()), props);
        var enregistrement = new EnregistrementSources(candidats, sources, versions, extractions, collectes,
                new VerificateurCitations());
        var proprietes = new CollecteProperties("ComparateurProgrammes/test", Duration.ofSeconds(5), 0, Duration.ZERO, 0);
        return new CollecteService(registre, web, proprietes, new ConvertisseurDocument(), new ExtracteurLiens(), new NettoyeurTexte(),
                enregistrement, bancEssai, extraction, catalogue);
    }

    private static ClientHttp.Document page(String texte) {
        StringBuilder html = new StringBuilder("<html><body><main>");
        texte.lines().forEach(ligne -> html.append("<p>").append(ligne).append("</p>"));
        html.append("</main></body></html>");
        return new ClientHttp.Document(html.toString().getBytes(StandardCharsets.UTF_8), "text/html; charset=UTF-8");
    }

    /** Un web en mémoire : pages connues, robots.txt facultatif, compteur de téléchargements. */
    private static final class FauxWeb implements ClientHttp {
        final Map<String, Document> pages = new HashMap<>();
        String robots;
        int telechargements;

        @Override
        public Document telecharger(URI url) {
            telechargements++;
            Document document = pages.get(url.toString());
            if (document == null) {
                throw new TelechargementException("Le site a répondu 403 pour " + url);
            }
            return document;
        }

        @Override
        public Optional<String> robotsTxt(URI site) {
            return Optional.ofNullable(robots);
        }
    }
}
