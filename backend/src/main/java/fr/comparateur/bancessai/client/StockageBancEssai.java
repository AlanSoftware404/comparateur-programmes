package fr.comparateur.bancessai.client;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.springframework.stereotype.Component;

import fr.comparateur.bancessai.config.BancEssaiProperties;

import tools.jackson.databind.json.JsonMapper;

/**
 * Accès au système de fichiers du banc d'essai : lecture des textes de programmes,
 * écriture des rapports. Le reste du banc d'essai ne manipule jamais de chemin directement.
 */
@Component
public class StockageBancEssai {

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
