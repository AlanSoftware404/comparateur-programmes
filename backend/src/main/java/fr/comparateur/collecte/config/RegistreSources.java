package fr.comparateur.collecte.config;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

import fr.comparateur.source.domaine.TypeDocument;

/**
 * Registre des sources officielles validées par un humain (donnees/sources.yml).
 * C'est la seule porte d'entrée d'un document dans le système : aucune source n'est ajoutée automatiquement.
 */
@ConfigurationProperties("comparateur.registre")
public record RegistreSources(List<CandidatRegistre> candidats) {

    public RegistreSources {
        candidats = candidats == null ? List.of() : candidats;
    }

    public record CandidatRegistre(String slug, String nom, String parti, List<SourceRegistre> sources) {

        public CandidatRegistre {
            sources = sources == null ? List.of() : sources;
        }
    }

    /**
     * @param fichierLocal nom du fichier texte dans donnees/programmes/ (conversion déjà faite), en attendant le collecteur
     */
    public record SourceRegistre(String titre, String url, TypeDocument type, String fichierLocal) {}
}
