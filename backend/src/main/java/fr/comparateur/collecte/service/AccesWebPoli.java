package fr.comparateur.collecte.service;

import java.net.URI;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

import fr.comparateur.collecte.client.ClientHttp;
import fr.comparateur.collecte.client.ClientHttp.Document;
import fr.comparateur.collecte.client.TelechargementException;
import fr.comparateur.collecte.config.CollecteProperties;

/**
 * Accès au web le temps d'une collecte, en robot respectueux :
 * robots.txt lu une fois par site et respecté, pause entre deux requêtes vers le même site.
 */
class AccesWebPoli {

    private final ClientHttp client;
    private final CollecteProperties proprietes;
    private final Map<String, RobotsTxt> robotsParSite = new HashMap<>();
    private final Map<String, Long> derniereRequeteParSite = new HashMap<>();

    AccesWebPoli(ClientHttp client, CollecteProperties proprietes) {
        this.client = client;
        this.proprietes = proprietes;
    }

    Document telecharger(URI url) {
        RobotsTxt robots = robotsParSite.computeIfAbsent(url.getHost(), site -> {
            patienter(url);
            return client.robotsTxt(url)
                    .map(contenu -> RobotsTxt.lire(contenu, proprietes.jetonRobots()))
                    .orElse(RobotsTxt.toutAutorise());
        });
        String chemin = url.getRawPath() + (url.getRawQuery() == null ? "" : "?" + url.getRawQuery());
        if (!robots.autorise(chemin)) {
            throw new TelechargementException("Le robots.txt de " + url.getHost() + " interdit ce document aux robots.");
        }
        patienter(url);
        return client.telecharger(url);
    }

    private void patienter(URI url) {
        Long derniere = derniereRequeteParSite.get(url.getHost());
        long pause = proprietes.pauseEntreRequetes().toMillis();
        if (derniere != null && pause > 0) {
            long attente = derniere + pause - System.currentTimeMillis();
            if (attente > 0) {
                dormir(Duration.ofMillis(attente));
            }
        }
        derniereRequeteParSite.put(url.getHost(), System.currentTimeMillis());
    }

    private static void dormir(Duration duree) {
        try {
            Thread.sleep(duree);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new TelechargementException("Collecte interrompue.", e);
        }
    }
}
