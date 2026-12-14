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
     * @param fichierLocal plan B : texte déjà converti dans donnees/programmes/, utilisé si le site bloque le téléchargement
     * @param suivreLiens  la page est un sommaire : le collecteur suit ses liens vers les pages situées sous la même
     *                     adresse (ex. /programme/livre/chapitre1) et traite chacune comme une source à part
     */
    public record SourceRegistre(String titre, String url, TypeDocument type, String fichierLocal, boolean suivreLiens) {}
}
