package fr.comparateur.bancessai;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import fr.comparateur.bancessai.BancEssai.Demande;
import fr.comparateur.bancessai.BancEssai.Essai;
import fr.comparateur.bancessai.BancEssai.Estimation;
import fr.comparateur.bancessai.BancEssai.Rapport;
import fr.comparateur.bancessai.BancEssai.SyntheseModele;
import fr.comparateur.extraction.ExtractionService;
import fr.comparateur.extraction.Metriques;
import fr.comparateur.extraction.ResultatExtraction;
import fr.comparateur.llm.CalculateurCout;
import fr.comparateur.llm.LlmProperties;
import fr.comparateur.llm.ModeleLlm;
import tools.jackson.databind.json.JsonMapper;

/**
 * Compare plusieurs modèles sur les mêmes textes : taux de citations vérifiées, nombre de mesures,
 * stabilité entre répétitions, coût et durée. Chaque lancement écrit un dossier de rapport
 * (rapport.md + une extraction JSON par essai, pour relire la qualité à la main).
 */
@Service
public class BancEssaiService {

    private static final Logger log = LoggerFactory.getLogger(BancEssaiService.class);
    /** Hypothèse pour l'estimation : ~4 caractères par token en français. */
    private static final int CARACTERES_PAR_TOKEN = 4;

    private final ExtractionService extraction;
    private final CalculateurCout calculateurCout;
    private final LlmProperties llmProps;
    private final BancEssaiProperties props;
    private final JsonMapper json;

    public BancEssaiService(ExtractionService extraction, CalculateurCout calculateurCout,
                            LlmProperties llmProps, BancEssaiProperties props, JsonMapper json) {
        this.extraction = extraction;
        this.calculateurCout = calculateurCout;
        this.llmProps = llmProps;
        this.props = props;
        this.json = json;
    }

    public List<String> fichiersDisponibles() {
        Path dossier = Path.of(props.dossierProgrammes());
        if (!Files.isDirectory(dossier)) {
            return List.of();
        }
        try (Stream<Path> fichiers = Files.list(dossier)) {
            return fichiers.map(p -> p.getFileName().toString())
                    .filter(n -> n.endsWith(".txt"))
                    .sorted()
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public Estimation estimer(Demande demande) {
        List<String> fichiers = choisirFichiers(demande);
        List<String> modeles = choisirModeles(demande);
        int repetitions = choisirRepetitions(demande);

        long tokensEntree = 0;
        BigDecimal coutMax = BigDecimal.ZERO;
        for (String fichier : fichiers) {
            long tokensFichier = lire(fichier).length() / CARACTERES_PAR_TOKEN + 1_000; // + instructions
            tokensEntree += tokensFichier;
            for (String cle : modeles) {
                BigDecimal unAppel = calculateurCout.coutUsd(llmProps.modeles().get(cle),
                        tokensFichier, llmProps.maxTokensSortie());
                coutMax = coutMax.add(unAppel.multiply(BigDecimal.valueOf(repetitions)));
            }
        }
        return new Estimation(fichiers, modeles, repetitions, fichiers.size() * modeles.size() * repetitions,
                tokensEntree, coutMax.setScale(2, RoundingMode.UP),
                "Plafond : chaque appel compté avec " + llmProps.maxTokensSortie()
                        + " tokens de sortie (le maximum autorisé). Le coût réel sera nettement inférieur.");
    }

    public Rapport lancer(Demande demande) {
        Estimation estimation = estimer(demande);
        String horodatage = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"));
        Path dossierRapport = Path.of(props.dossierRapports(), "banc-essai_" + horodatage);
        creerDossier(dossierRapport);

        List<Essai> essais = new ArrayList<>();
        for (String fichier : estimation.fichiers()) {
            String texte = lire(fichier);
            for (String modele : estimation.modeles()) {
                for (int r = 1; r <= estimation.repetitions(); r++) {
                    log.info("Banc d'essai : {} / {} / répétition {}", fichier, modele, r);
                    essais.add(executer(texte, fichier, modele, r, dossierRapport));
                }
            }
        }

        List<SyntheseModele> syntheses = estimation.modeles().stream()
                .map(m -> synthetiser(m, essais.stream().filter(e -> e.modele().equals(m)).toList()))
                .toList();
        BigDecimal total = syntheses.stream().map(SyntheseModele::coutTotalUsd).reduce(BigDecimal.ZERO, BigDecimal::add);

        Rapport rapport = new Rapport(horodatage, estimation, syntheses, essais, total,
                dossierRapport.toAbsolutePath().normalize().toString());
        ecrire(dossierRapport.resolve("rapport.md"), RapportMarkdown.generer(rapport));
        ecrire(dossierRapport.resolve("rapport.json"), json.writerWithDefaultPrettyPrinter().writeValueAsString(rapport));
        return rapport;
    }

    private Essai executer(String texte, String fichier, String modele, int repetition, Path dossierRapport) {
        try {
            ResultatExtraction resultat = extraction.extraire(texte, modele);
            String nom = fichier.replace(".txt", "") + "_" + modele + "_" + repetition + ".json";
            ecrire(dossierRapport.resolve(nom), json.writerWithDefaultPrettyPrinter().writeValueAsString(resultat));
            return new Essai(fichier, modele, repetition, resultat.metriques(), null);
        } catch (RuntimeException e) {
            log.warn("Échec {} / {} / {} : {}", fichier, modele, repetition, e.getMessage());
            return new Essai(fichier, modele, repetition, null, e.getClass().getSimpleName() + " : " + e.getMessage());
        }
    }

    static SyntheseModele synthetiser(String modele, List<Essai> essais) {
        List<Metriques> ok = essais.stream().map(Essai::metriques).filter(m -> m != null).toList();
        double taux = ok.stream().mapToDouble(Metriques::tauxVerification).average().orElse(0);
        double moyenne = ok.stream().mapToInt(Metriques::nbMesures).average().orElse(0);
        double variance = ok.stream().mapToDouble(m -> Math.pow(m.nbMesures() - moyenne, 2)).average().orElse(0);
        BigDecimal cout = ok.stream().map(Metriques::coutUsd).reduce(BigDecimal.ZERO, BigDecimal::add);
        long duree = (long) ok.stream().mapToLong(Metriques::dureeMs).average().orElse(0);
        return new SyntheseModele(modele, essais.size(), essais.size() - ok.size(),
                taux, moyenne, Math.sqrt(variance), cout, duree);
    }

    private List<String> choisirFichiers(Demande demande) {
        List<String> disponibles = fichiersDisponibles();
        List<String> demandes = demande.fichiers() == null || demande.fichiers().isEmpty() ? disponibles : demande.fichiers();
        if (demandes.isEmpty()) {
            throw new IllegalArgumentException("Aucun fichier .txt dans " + Path.of(props.dossierProgrammes()).toAbsolutePath().normalize());
        }
        for (String f : demandes) {
            if (!disponibles.contains(f)) {
                throw new IllegalArgumentException("Fichier introuvable : " + f + ". Disponibles : " + disponibles);
            }
        }
        return demandes;
    }

    private List<String> choisirModeles(Demande demande) {
        List<String> tous = List.copyOf(llmProps.modeles().keySet());
        List<String> demandes = demande.modeles() == null || demande.modeles().isEmpty() ? tous : demande.modeles();
        for (String m : demandes) {
            if (!llmProps.modeles().containsKey(m)) {
                throw new IllegalArgumentException("Modèle inconnu : " + m + ". Disponibles : " + tous);
            }
        }
        return demandes;
    }

    private int choisirRepetitions(Demande demande) {
        int r = demande.repetitions() == null ? 1 : demande.repetitions();
        if (r < 1 || r > props.repetitionsMax()) {
            throw new IllegalArgumentException("Répétitions entre 1 et " + props.repetitionsMax() + ".");
        }
        return r;
    }

    private String lire(String fichier) {
        try {
            return Files.readString(Path.of(props.dossierProgrammes()).resolve(fichier), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void creerDossier(Path dossier) {
        try {
            Files.createDirectories(dossier);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void ecrire(Path fichier, String contenu) {
        try {
            Files.writeString(fichier, contenu, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static String pourcentage(double d) {
        return String.format(Locale.FRENCH, "%.1f %%", d * 100);
    }
}
