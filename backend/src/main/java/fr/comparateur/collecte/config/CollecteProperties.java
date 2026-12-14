package fr.comparateur.collecte.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Règles de politesse et limites du collecteur.
 *
 * @param userAgent           identité annoncée aux sites (avec un lien vers le projet, pour qu'un webmaster sache qui passe)
 * @param delai               délai maximal d'une requête (connexion + lecture)
 * @param tailleMaxOctets     au-delà, le document est refusé (protège la mémoire et la base)
 * @param pauseEntreRequetes  pause entre deux requêtes vers le même site
 * @param maxPagesParSommaire au-delà, les liens d'un sommaire sont ignorés (garde-fou contre un site qui boucle)
 */
@ConfigurationProperties("comparateur.collecte")
public record CollecteProperties(String userAgent, Duration delai, long tailleMaxOctets, Duration pauseEntreRequetes,
                                 int maxPagesParSommaire) {

    public CollecteProperties {
        userAgent = userAgent == null ? "ComparateurProgrammes/0.1" : userAgent;
        delai = delai == null ? Duration.ofSeconds(30) : delai;
        tailleMaxOctets = tailleMaxOctets <= 0 ? 50L * 1024 * 1024 : tailleMaxOctets;
        pauseEntreRequetes = pauseEntreRequetes == null ? Duration.ofSeconds(1) : pauseEntreRequetes;
        maxPagesParSommaire = maxPagesParSommaire <= 0 ? 100 : maxPagesParSommaire;
    }

    /** Le jeton court du user-agent, celui que robots.txt peut viser (« ComparateurProgrammes »). */
    public String jetonRobots() {
        return userAgent.split("[/\\s]")[0];
    }
}
