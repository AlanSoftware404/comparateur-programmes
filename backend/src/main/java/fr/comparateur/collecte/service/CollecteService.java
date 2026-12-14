package fr.comparateur.collecte.service;

import java.math.BigDecimal;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import fr.comparateur.bancessai.service.BancEssaiService;
import fr.comparateur.collecte.client.ClientHttp;
import fr.comparateur.collecte.client.ClientHttp.Document;
import fr.comparateur.collecte.client.TelechargementException;
import fr.comparateur.collecte.config.CollecteProperties;
import fr.comparateur.collecte.config.RegistreSources;
import fr.comparateur.collecte.config.RegistreSources.CandidatRegistre;
import fr.comparateur.collecte.config.RegistreSources.SourceRegistre;
import fr.comparateur.collecte.domaine.ConversionException;
import fr.comparateur.collecte.domaine.LienSommaire;
import fr.comparateur.collecte.domaine.RegistreInvalideException;
import fr.comparateur.collecte.domaine.ResultatCollecte;
import fr.comparateur.collecte.domaine.StatutCollecte;
import fr.comparateur.collecte.domaine.TexteNettoye;
import fr.comparateur.collecte.service.EnregistrementSources.VersionEnregistree;
import fr.comparateur.extraction.domaine.ResultatExtraction;
import fr.comparateur.extraction.persistance.ExtractionEntite;
import fr.comparateur.extraction.service.ExtractionService;
import fr.comparateur.extraction.service.InstructionsExtraction;
import fr.comparateur.llm.service.CatalogueModeles;
import fr.comparateur.source.domaine.OrigineVersion;
import fr.comparateur.source.domaine.TypeDocument;
import fr.comparateur.source.persistance.SourceEntite;

/**
 * Le collecteur : pour chaque source du registre, télécharge le document officiel, le convertit en texte,
 * le nettoie, et n'enregistre une nouvelle version que si l'empreinte du texte a changé.
 *
 * L'extraction (payante) n'est lancée que sur demande, et jamais deux fois pour le même texte, le même modèle
 * et le même prompt. Plan B : si le site bloque le téléchargement, le fichier déposé dans donnees/programmes/
 * (champ fichier-local du registre) est utilisé, et le bilan le signale.
 * Une source marquée suivre-liens est un sommaire : chaque page du document qu'il référence devient une source.
 */
@Service
public class CollecteService {

    private static final Logger LOG = LoggerFactory.getLogger(CollecteService.class);

    private final RegistreSources registre;
    private final ClientHttp clientHttp;
    private final CollecteProperties proprietes;
    private final ConvertisseurDocument convertisseur;
    private final ExtracteurLiens extracteurLiens;
    private final NettoyeurTexte nettoyeur;
    private final EnregistrementSources enregistrement;
    private final BancEssaiService bancEssai;
    private final ExtractionService extraction;
    private final CatalogueModeles catalogue;

    public CollecteService(RegistreSources registre, ClientHttp clientHttp, CollecteProperties proprietes,
                           ConvertisseurDocument convertisseur, ExtracteurLiens extracteurLiens, NettoyeurTexte nettoyeur,
                           EnregistrementSources enregistrement, BancEssaiService bancEssai,
                           ExtractionService extraction, CatalogueModeles catalogue) {
        this.registre = registre;
        this.clientHttp = clientHttp;
        this.proprietes = proprietes;
        this.convertisseur = convertisseur;
        this.extracteurLiens = extracteurLiens;
        this.nettoyeur = nettoyeur;
        this.enregistrement = enregistrement;
        this.bancEssai = bancEssai;
        this.extraction = extraction;
        this.catalogue = catalogue;
    }

    /**
     * @param slugCandidat un seul candidat, ou null pour tout le registre
     * @param extraire     lancer l'extraction (payante) avec le modèle par défaut sur les versions pas encore analysées
     */
    public List<ResultatCollecte> collecter(String slugCandidat, boolean extraire) {
        List<CandidatRegistre> candidats = registre.candidats().stream()
                .filter(c -> slugCandidat == null || c.slug().equals(slugCandidat))
                .toList();
        if (candidats.isEmpty()) {
            throw new RegistreInvalideException(slugCandidat == null
                    ? "Le registre des sources (donnees/sources.yml) est vide."
                    : "Candidat inconnu du registre : " + slugCandidat);
        }
        AccesWebPoli web = new AccesWebPoli(clientHttp, proprietes);
        List<ResultatCollecte> bilan = new ArrayList<>();
        for (CandidatRegistre candidat : candidats) {
            for (SourceRegistre source : candidat.sources()) {
                List<ResultatCollecte> resultats = source.suivreLiens()
                        ? collecterSommaire(web, candidat, source, extraire)
                        : List.of(collecterSource(web, candidat, source, extraire, null));
                resultats.forEach(r -> LOG.info("Collecte {} / {} : {} {}", candidat.slug(), r.source(), r.statut(),
                        r.message() == null ? "" : "(" + r.message() + ")"));
                bilan.addAll(resultats);
            }
        }
        return bilan;
    }

    /**
     * Un programme publié en ligne, un chapitre par page : le sommaire est enregistré comme une source dont le texte
     * est la liste de ses liens (son empreinte change si un chapitre est ajouté ou renommé), puis chaque page trouvée
     * est collectée comme une source à part entière, rattachée au sommaire. Le sommaire lui-même n'est jamais extrait.
     */
    private List<ResultatCollecte> collecterSommaire(AccesWebPoli web, CandidatRegistre candidat, SourceRegistre entree,
                                                     boolean extraire) {
        try {
            EnregistrementSources.verifierEntree(entree, candidat.slug() + " / " + entree.titre());
        } catch (RegistreInvalideException e) {
            return List.of(ResultatCollecte.erreur(candidat.slug(), entree.titre(), entree.url(), e.getMessage()));
        }
        SourceEntite sommaire = enregistrement.enregistrerSource(candidat, entree);

        Document page;
        List<LienSommaire> liens;
        try {
            page = web.telecharger(URI.create(entree.url()));
            liens = extracteurLiens.liens(page.contenu(), entree.url());
        } catch (TelechargementException e) {
            enregistrement.journaliser(sommaire, StatutCollecte.ERREUR, null, e.getMessage());
            return List.of(ResultatCollecte.erreur(candidat.slug(), entree.titre(), entree.url(), e.getMessage()));
        }
        if (liens.isEmpty()) {
            String message = "Aucune page trouvée sous l'adresse du sommaire : vérifier l'URL ou retirer suivre-liens.";
            enregistrement.journaliser(sommaire, StatutCollecte.ERREUR, null, message);
            return List.of(ResultatCollecte.erreur(candidat.slug(), entree.titre(), entree.url(), message));
        }
        String message = liens.size() + " pages trouvées.";
        if (liens.size() > proprietes.maxPagesParSommaire()) {
            message = liens.size() + " pages trouvées, seules les " + proprietes.maxPagesParSommaire()
                    + " premières sont suivies (comparateur.collecte.max-pages-par-sommaire).";
            liens = liens.subList(0, proprietes.maxPagesParSommaire());
        }

        StringBuilder plan = new StringBuilder();
        liens.forEach(l -> plan.append(l.titre()).append(" — ").append(l.url()).append('\n'));
        VersionEnregistree version = enregistrement.enregistrerVersion(sommaire, plan.toString(),
                OrigineVersion.TELECHARGEMENT, page.contenu(), page.typeContenu());
        StatutCollecte statut = version.nouvelle() ? StatutCollecte.NOUVELLE_VERSION : StatutCollecte.INCHANGEE;
        enregistrement.journaliser(sommaire, statut, version.version(), message);

        List<ResultatCollecte> bilan = new ArrayList<>();
        bilan.add(new ResultatCollecte(candidat.slug(), entree.titre(), entree.url(), statut, OrigineVersion.TELECHARGEMENT,
                version.version().getId(), version.version().getEmpreinte().substring(0, 12), plan.length(), List.of(),
                null, null, null, null, message));
        for (LienSommaire lien : liens) {
            TypeDocument type = lien.url().toLowerCase().endsWith(".pdf") ? TypeDocument.PDF : TypeDocument.HTML;
            bilan.add(collecterSource(web, candidat, new SourceRegistre(lien.titre(), lien.url(), type, null, false),
                    extraire, sommaire));
        }
        return bilan;
    }

    /** @param parent le sommaire d'où la page a été découverte, ou null pour une source inscrite au registre */
    private ResultatCollecte collecterSource(AccesWebPoli web, CandidatRegistre candidat, SourceRegistre entree,
                                             boolean extraire, SourceEntite parent) {
        try {
            EnregistrementSources.verifierEntree(entree, candidat.slug() + " / " + entree.titre());
        } catch (RegistreInvalideException e) {
            return ResultatCollecte.erreur(candidat.slug(), entree.titre(), entree.url(), e.getMessage());
        }
        SourceEntite source = enregistrement.enregistrerSource(candidat, entree, parent);

        TexteObtenu obtenu;
        try {
            obtenu = obtenirTexte(web, entree);
        } catch (TelechargementException | ConversionException e) {
            enregistrement.journaliser(source, StatutCollecte.ERREUR, null, e.getMessage());
            return ResultatCollecte.erreur(candidat.slug(), entree.titre(), entree.url(), e.getMessage());
        }

        VersionEnregistree version = enregistrement.enregistrerVersion(source, obtenu.texte(), obtenu.origine(),
                obtenu.contenuOriginal(), obtenu.typeContenu());
        StatutCollecte statut = version.nouvelle() ? StatutCollecte.NOUVELLE_VERSION : StatutCollecte.INCHANGEE;
        enregistrement.journaliser(source, statut, version.version(), obtenu.message());

        Analyse analyse = extraire ? analyser(version) : Analyse.AUCUNE;
        String message = joindre(obtenu.message(), analyse.erreur());
        return new ResultatCollecte(candidat.slug(), entree.titre(), entree.url(), statut, obtenu.origine(),
                version.version().getId(), version.version().getEmpreinte().substring(0, 12), obtenu.texte().length(),
                obtenu.lignesRetirees(), analyse.extractionId(), analyse.nbMesures(), analyse.nbCitationsVerifiees(),
                analyse.coutUsd(), message);
    }

    private record TexteObtenu(String texte, OrigineVersion origine, byte[] contenuOriginal, String typeContenu,
                               List<String> lignesRetirees, String message) {}

    private TexteObtenu obtenirTexte(AccesWebPoli web, SourceRegistre entree) {
        try {
            Document document = web.telecharger(URI.create(entree.url()));
            String brut = convertisseur.convertir(document.contenu(), entree.type(), document.typeContenu());
            TexteNettoye nettoye = nettoyeur.nettoyer(brut);
            return new TexteObtenu(nettoye.texte(), OrigineVersion.TELECHARGEMENT, document.contenu(),
                    document.typeContenu(), nettoye.lignesRetirees(), null);
        } catch (TelechargementException | ConversionException e) {
            if (entree.fichierLocal() == null || !bancEssai.fichiersDisponibles().contains(entree.fichierLocal())) {
                throw e;
            }
            // Plan B : le texte préparé à la main est utilisé tel quel (déjà relu et nettoyé)
            return new TexteObtenu(bancEssai.lireProgramme(entree.fichierLocal()), OrigineVersion.FICHIER_LOCAL,
                    null, null, List.of(), "Téléchargement impossible (" + e.getMessage()
                    + ") : fichier local " + entree.fichierLocal() + " utilisé.");
        }
    }

    private record Analyse(Long extractionId, Integer nbMesures, Integer nbCitationsVerifiees, BigDecimal coutUsd,
                           String erreur) {
        static final Analyse AUCUNE = new Analyse(null, null, null, null, null);
    }

    /** Extraction avec le modèle par défaut, sauf si ce texte a déjà été analysé avec ce modèle et ce prompt. */
    private Analyse analyser(VersionEnregistree version) {
        String modele = catalogue.resoudre(null);
        String prompt = InstructionsExtraction.VERSION;
        if (enregistrement.extractionExiste(version.version(), modele, prompt)) {
            return new Analyse(null, null, null, BigDecimal.ZERO,
                    "Déjà analysé avec " + modele + " (prompt " + prompt + ") : aucun nouvel appel.");
        }
        try {
            ResultatExtraction resultat = extraction.extraire(version.version().getTexte(), modele);
            ExtractionEntite enregistree = enregistrement.enregistrerExtraction(version.version(), modele, prompt, resultat);
            return new Analyse(enregistree.getId(), resultat.metriques().nbMesures(),
                    resultat.metriques().nbCitationsVerifiees(), resultat.metriques().coutUsd(), null);
        } catch (RuntimeException e) {
            LOG.warn("Extraction impossible pour la version {}", version.version().getId(), e);
            return new Analyse(null, null, null, null, "Extraction impossible : " + e.getMessage());
        }
    }

    private static String joindre(String a, String b) {
        if (a == null) {
            return b;
        }
        return b == null ? a : a + " " + b;
    }
}
