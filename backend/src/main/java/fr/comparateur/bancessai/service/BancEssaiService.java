package fr.comparateur.bancessai.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import fr.comparateur.bancessai.client.StockageBancEssai;
import fr.comparateur.bancessai.client.StockageBancEssai.DossierRapport;
import fr.comparateur.bancessai.config.BancEssaiProperties;
import fr.comparateur.bancessai.domaine.BancEssaiInvalideException;
import fr.comparateur.bancessai.domaine.Essai;
import fr.comparateur.bancessai.domaine.Estimation;
import fr.comparateur.bancessai.domaine.ParametresBancEssai;
import fr.comparateur.bancessai.domaine.RapportBancEssai;
import fr.comparateur.bancessai.domaine.SyntheseModele;
import fr.comparateur.extraction.domaine.ResultatExtraction;
import fr.comparateur.extraction.service.ExtractionService;
import fr.comparateur.llm.service.CalculateurCout;
import fr.comparateur.llm.service.CatalogueModeles;

/**
 * Compare plusieurs modèles sur les mêmes textes : taux de citations vérifiées, nombre de mesures,
 * stabilité entre répétitions, coût et durée. Chaque lancement écrit un dossier de rapport
 * (rapport.md, rapport.json et une extraction JSON par essai, pour relire la qualité à la main).
 */
@Service
public class BancEssaiService {

    private static final Logger log = LoggerFactory.getLogger(BancEssaiService.class);
    /** Hypothèse pour l'estimation : ~4 caractères par token en français. */
    private static final int CARACTERES_PAR_TOKEN = 4;
    /** Tokens ajoutés par les instructions système à chaque appel. */
    private static final int TOKENS_INSTRUCTIONS = 1_000;
    private static final DateTimeFormatter HORODATAGE = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");

    private final ExtractionService extraction;
    private final CatalogueModeles catalogue;
    private final CalculateurCout calculateurCout;
    private final StockageBancEssai stockage;
    private final int repetitionsMax;

    public BancEssaiService(ExtractionService extraction, CatalogueModeles catalogue, CalculateurCout calculateurCout,
                            StockageBancEssai stockage, BancEssaiProperties props) {
        this.extraction = extraction;
        this.catalogue = catalogue;
        this.calculateurCout = calculateurCout;
        this.stockage = stockage;
        this.repetitionsMax = props.repetitionsMax();
    }

    public List<String> fichiersDisponibles() {
        return stockage.listerProgrammes();
    }

    public String lireProgramme(String fichier) {
        if (!stockage.listerProgrammes().contains(fichier)) {
            throw new BancEssaiInvalideException("Fichier introuvable dans donnees/programmes : " + fichier);
        }
        return stockage.lireProgramme(fichier);
    }

    /** L'extraction enregistrée d'un essai réussi d'un rapport existant. */
    public ResultatExtraction lireExtraction(String dossier, String fichier, String modele, int repetition) {
        RapportBancEssai rapport = stockage.lireRapport(dossier);
        Essai essai = rapport.essais().stream()
                .filter(e -> e.fichier().equals(fichier) && e.modele().equals(modele) && e.repetition() == repetition)
                .findFirst()
                .orElseThrow(() -> new BancEssaiInvalideException("Aucun essai " + fichier + " / " + modele
                        + " / répétition " + repetition + " dans " + dossier));
        if (!essai.estReussi()) {
            throw new BancEssaiInvalideException("Cet essai a échoué, rien à importer : " + essai.erreur());
        }
        return stockage.lireExtraction(dossier, StockageBancEssai.nomExtraction(fichier, modele, repetition));
    }

    public Estimation estimer(ParametresBancEssai parametres) {
        List<String> fichiers = choisirFichiers(parametres.fichiers());
        List<String> modeles = choisirModeles(parametres.modeles());
        int repetitions = choisirRepetitions(parametres.repetitions());
        int maxSortie = catalogue.maxTokensSortie();

        long tokensEntree = 0;
        BigDecimal coutMax = BigDecimal.ZERO;
        for (String fichier : fichiers) {
            long tokensFichier = stockage.lireProgramme(fichier).length() / CARACTERES_PAR_TOKEN + TOKENS_INSTRUCTIONS;
            tokensEntree += tokensFichier;
            for (String cle : modeles) {
                BigDecimal unAppel = calculateurCout.coutUsd(catalogue.trouver(cle), tokensFichier, maxSortie);
                coutMax = coutMax.add(unAppel.multiply(BigDecimal.valueOf(repetitions)));
            }
        }
        return new Estimation(fichiers, modeles, repetitions, fichiers.size() * modeles.size() * repetitions,
                tokensEntree, coutMax.setScale(2, RoundingMode.UP),
                "Plafond : chaque appel compté avec " + maxSortie
                        + " tokens de sortie (le maximum autorisé). Le coût réel sera nettement inférieur.");
    }

    public RapportBancEssai lancer(ParametresBancEssai parametres) {
        Estimation estimation = estimer(parametres);
        String horodatage = LocalDateTime.now().format(HORODATAGE);
        DossierRapport dossier = stockage.creerDossierRapport("banc-essai_" + horodatage);

        List<Essai> essais = new ArrayList<>();
        for (String fichier : estimation.fichiers()) {
            String texte = stockage.lireProgramme(fichier);
            for (String modele : estimation.modeles()) {
                for (int r = 1; r <= estimation.repetitions(); r++) {
                    essais.add(executer(texte, fichier, modele, r, dossier));
                }
            }
        }

        List<SyntheseModele> syntheses = estimation.modeles().stream()
                .map(m -> SyntheseModele.calculer(m, essais.stream().filter(e -> e.modele().equals(m)).toList()))
                .toList();
        BigDecimal total = syntheses.stream().map(SyntheseModele::coutTotalUsd).reduce(BigDecimal.ZERO, BigDecimal::add);

        RapportBancEssai rapport = new RapportBancEssai(horodatage, estimation, syntheses, essais, total, dossier.chemin());
        dossier.ecrireTexte("rapport.md", RapportMarkdown.generer(rapport));
        dossier.ecrireJson("rapport.json", rapport);
        return rapport;
    }

    /** Un échec (API, quota, format) est consigné dans le rapport sans interrompre le reste du banc. */
    private Essai executer(String texte, String fichier, String modele, int repetition, DossierRapport dossier) {
        log.info("Banc d'essai : {} / {} / répétition {}", fichier, modele, repetition);
        try {
            ResultatExtraction resultat = extraction.extraire(texte, modele);
            dossier.ecrireJson(StockageBancEssai.nomExtraction(fichier, modele, repetition), resultat);
            return Essai.reussi(fichier, modele, repetition, resultat.metriques());
        } catch (RuntimeException e) {
            String description = decrireErreur(e);
            log.warn("Échec {} / {} / {} : {}", fichier, modele, repetition, description, e);
            return Essai.echoue(fichier, modele, repetition, description);
        }
    }

    /**
     * Message de l'exception suivi de sa cause racine : les SDK enveloppent souvent la vraie raison
     * (délai dépassé, connexion coupée) dans un message générique comme « Request failed ».
     */
    static String decrireErreur(Throwable e) {
        Throwable racine = e;
        while (racine.getCause() != null && racine.getCause() != racine) {
            racine = racine.getCause();
        }
        String description = e.getClass().getSimpleName() + " : " + e.getMessage();
        if (racine != e) {
            description += " (cause : " + racine.getClass().getSimpleName() + " : " + racine.getMessage() + ")";
        }
        return description;
    }

    private List<String> choisirFichiers(List<String> demandes) {
        List<String> disponibles = stockage.listerProgrammes();
        List<String> choisis = demandes == null || demandes.isEmpty() ? disponibles : demandes;
        if (choisis.isEmpty()) {
            throw new BancEssaiInvalideException("Aucun fichier .txt dans " + stockage.cheminProgrammes());
        }
        for (String fichier : choisis) {
            if (!disponibles.contains(fichier)) {
                throw new BancEssaiInvalideException("Fichier introuvable : " + fichier + ". Disponibles : " + disponibles);
            }
        }
        return choisis;
    }

    private List<String> choisirModeles(List<String> demandes) {
        List<String> choisis = demandes == null || demandes.isEmpty() ? catalogue.cles() : demandes;
        choisis.forEach(catalogue::trouver); // lève ModeleInconnuException si une clé n'existe pas
        return choisis;
    }

    private int choisirRepetitions(Integer demandees) {
        int repetitions = demandees == null ? 1 : demandees;
        if (repetitions < 1 || repetitions > repetitionsMax) {
            throw new BancEssaiInvalideException("Répétitions entre 1 et " + repetitionsMax + ".");
        }
        return repetitions;
    }
}
