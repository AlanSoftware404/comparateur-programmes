package fr.comparateur.bancessai.client;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.springframework.stereotype.Component;

import fr.comparateur.bancessai.config.BancEssaiProperties;
import fr.comparateur.bancessai.domaine.RapportBancEssai;
import fr.comparateur.bancessai.domaine.RapportIntrouvableException;
import fr.comparateur.extraction.domaine.ResultatExtraction;

import tools.jackson.databind.json.JsonMapper;

/**
 * Accès au système de fichiers du banc d'essai : lecture des textes de programmes,
 * écriture et relecture des rapports. Le reste du banc d'essai ne manipule jamais de chemin directement.
 */
@Component
public class StockageBancEssai {

    static final String RAPPORT_JSON = "rapport.json";
    private static final Pattern NOM_DOSSIER = Pattern.compile("banc-essai_[0-9_-]+");

    private final Path dossierProgrammes;
    private final Path dossierRapports;
    private final JsonMapper json;

    public StockageBancEssai(BancEssaiProperties props, JsonMapper json) {
        this.dossierProgrammes = Path.of(props.dossierProgrammes());
        this.dossierRapports = Path.of(props.dossierRapports());
        this.json = json;
    }

    /** Noms des fichiers .txt disponibles, triés. */
    public List<String> listerProgrammes() {
        if (!Files.isDirectory(dossierProgrammes)) {
            return List.of();
        }
        try (Stream<Path> fichiers = Files.list(dossierProgrammes)) {
            return fichiers.map(p -> p.getFileName().toString())
                    .filter(nom -> nom.endsWith(".txt"))
                    .sorted()
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public String lireProgramme(String nomFichier) {
        try {
            return Files.readString(dossierProgrammes.resolve(nomFichier), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public String cheminProgrammes() {
        return dossierProgrammes.toAbsolutePath().normalize().toString();
    }

    /** Noms des dossiers de rapports existants, du plus récent au plus ancien. */
    public List<String> listerDossiersRapports() {
        if (!Files.isDirectory(dossierRapports)) {
            return List.of();
        }
        try (Stream<Path> dossiers = Files.list(dossierRapports)) {
            return dossiers.filter(p -> Files.isRegularFile(p.resolve(RAPPORT_JSON)))
                    .map(p -> p.getFileName().toString())
                    .filter(nom -> NOM_DOSSIER.matcher(nom).matches())
                    .sorted(Comparator.reverseOrder())
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public RapportBancEssai lireRapport(String dossier) {
        return lireJson(cheminRapport(dossier).resolve(RAPPORT_JSON), RapportBancEssai.class);
    }

    public ResultatExtraction lireExtraction(String dossier, String nomFichierJson) {
        return lireJson(cheminRapport(dossier).resolve(nomFichierJson), ResultatExtraction.class);
    }

    /** Nom du fichier JSON d'une extraction dans un dossier de rapport (seule convention de nommage du projet). */
    public static String nomExtraction(String fichierProgramme, String modele, int repetition) {
        return fichierProgramme.replace(".txt", "") + "_" + modele + "_" + repetition + ".json";
    }

    /** Refuse tout nom qui ne ressemble pas à un dossier de banc d'essai (pas de remontée dans l'arborescence). */
    private Path cheminRapport(String dossier) {
        if (dossier == null || !NOM_DOSSIER.matcher(dossier).matches()
                || !Files.isRegularFile(dossierRapports.resolve(dossier).resolve(RAPPORT_JSON))) {
            throw new RapportIntrouvableException("Rapport introuvable : " + dossier);
        }
        return dossierRapports.resolve(dossier);
    }

    private <T> T lireJson(Path fichier, Class<T> type) {
        if (!Files.isRegularFile(fichier)) {
            throw new RapportIntrouvableException("Fichier de rapport introuvable : " + fichier.getFileName());
        }
        return json.readValue(fichier.toFile(), type);
    }

    /** Crée le dossier d'un lancement et renvoie un accès en écriture limité à ce dossier. */
    public DossierRapport creerDossierRapport(String nom) {
        Path dossier = dossierRapports.resolve(nom);
        try {
            Files.createDirectories(dossier);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return new DossierRapport(dossier);
    }

    public final class DossierRapport {

        private final Path dossier;

        private DossierRapport(Path dossier) {
            this.dossier = dossier;
        }

        public String chemin() {
            return dossier.toAbsolutePath().normalize().toString();
        }

        public void ecrireTexte(String nomFichier, String contenu) {
            try {
                Files.writeString(dossier.resolve(nomFichier), contenu, StandardCharsets.UTF_8);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }

        public void ecrireJson(String nomFichier, Object objet) {
            ecrireTexte(nomFichier, json.writerWithDefaultPrettyPrinter().writeValueAsString(objet));
        }
    }
}
