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
import fr.comparateur.source.persistance.SourceEntite;

/**
 * Le collecteur : pour chaque source du registre, télécharge le document officiel, le convertit en texte,
 * le nettoie, et n'enregistre une nouvelle version que si l'empreinte du texte a changé.
 *
 * L'extraction (payante) n'est lancée que sur demande, et jamais deux fois pour le même texte, le même modèle
 * et le même prompt. Plan B : si le site bloque le téléchargement, le fichier déposé dans donnees/programmes/
 * (champ fichier-local du registre) est utilisé, et le bilan le signale.
 */
@Service
public class CollecteService {

    private static final Logger LOG = LoggerFactory.getLogger(CollecteService.class);

    private final RegistreSources registre;
    private final ClientHttp clientHttp;
    private final CollecteProperties proprietes;
    private final ConvertisseurDocument convertisseur;
    private final NettoyeurTexte nettoyeur;
    private final EnregistrementSources enregistrement;
    private final BancEssaiService bancEssai;
    private final ExtractionService extraction;
    private final CatalogueModeles catalogue;

    public CollecteService(RegistreSources registre, ClientHttp clientHttp, CollecteProperties proprietes,
                           ConvertisseurDocument convertisseur, NettoyeurTexte nettoyeur,
                           EnregistrementSources enregistrement, BancEssaiService bancEssai,
                           ExtractionService extraction, CatalogueModeles catalogue) {
        this.registre = registre;
        this.clientHttp = clientHttp;
        this.proprietes = proprietes;
        this.convertisseur = convertisseur;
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
                ResultatCollecte resultat = collecterSource(web, candidat, source, extraire);
                LOG.info("Collecte {} / {} : {} {}", candidat.slug(), source.titre(), resultat.statut(),
                        resultat.message() == null ? "" : "(" + resultat.message() + ")");
                bilan.add(resultat);
            }
        }
        return bilan;
    }

    private ResultatCollecte collecterSource(AccesWebPoli web, CandidatRegistre candidat, SourceRegistre entree,
                                             boolean extraire) {
        try {
            EnregistrementSources.verifierEntree(entree, candidat.slug() + " / " + entree.titre());
        } catch (RegistreInvalideException e) {
            return ResultatCollecte.erreur(candidat.slug(), entree.titre(), entree.url(), e.getMessage());
        }
        SourceEntite source = enregistrement.enregistrerSource(candidat, entree);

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
