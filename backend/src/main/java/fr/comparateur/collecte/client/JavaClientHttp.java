package fr.comparateur.collecte.client;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

import org.springframework.stereotype.Component;

import fr.comparateur.collecte.config.CollecteProperties;

/** Client HTTP du JDK : suit les redirections, s'identifie, refuse les documents trop gros. */
@Component
public class JavaClientHttp implements ClientHttp {

    private final CollecteProperties proprietes;
    private final HttpClient client;

    public JavaClientHttp(CollecteProperties proprietes) {
        this.proprietes = proprietes;
        this.client = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NORMAL)
                .connectTimeout(proprietes.delai())
                .build();
    }

    @Override
    public Document telecharger(URI url) {
        HttpResponse<InputStream> reponse = envoyer(url);
        if (reponse.statusCode() != 200) {
            fermer(reponse);
            throw new TelechargementException("Le site a répondu " + reponse.statusCode() + " pour " + url);
        }
        String type = reponse.headers().firstValue("Content-Type").orElse(null);
        return new Document(lireBorne(reponse, url), type);
    }

    @Override
    public Optional<String> robotsTxt(URI site) {
        URI robots = site.resolve("/robots.txt");
        HttpResponse<InputStream> reponse = envoyer(robots);
        int code = reponse.statusCode();
        if (code >= 400 && code < 500) {
            fermer(reponse);
            return Optional.empty(); // pas de robots.txt lisible (404, 403…) : tout est autorisé (RFC 9309)
        }
        if (code != 200) {
            fermer(reponse);
            // erreur serveur : dans le doute, on considère que tout est interdit (RFC 9309)
            throw new TelechargementException("robots.txt indisponible (" + code + ") pour " + site.getHost()
                    + " : collecte reportée.");
        }
        return Optional.of(new String(lireBorne(reponse, robots), StandardCharsets.UTF_8));
    }

    private HttpResponse<InputStream> envoyer(URI url) {
        HttpRequest requete = HttpRequest.newBuilder(url)
                .header("User-Agent", proprietes.userAgent())
                .timeout(proprietes.delai())
                .GET()
                .build();
        try {
            return client.send(requete, HttpResponse.BodyHandlers.ofInputStream());
        } catch (IOException e) {
            throw new TelechargementException("Site injoignable : " + url + " (" + e.getMessage() + ")", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new TelechargementException("Téléchargement interrompu : " + url, e);
        }
    }

    /** Lit au plus tailleMaxOctets + 1 octets : au-delà, on s'arrête sans tout charger en mémoire. */
    private byte[] lireBorne(HttpResponse<InputStream> reponse, URI url) {
        long max = proprietes.tailleMaxOctets();
        try (InputStream flux = reponse.body()) {
            byte[] contenu = flux.readNBytes((int) Math.min(Integer.MAX_VALUE - 8, max + 1));
            if (contenu.length > max) {
                throw new TelechargementException("Document trop volumineux (> " + max / (1024 * 1024) + " Mo) : " + url);
            }
            return contenu;
        } catch (IOException e) {
            throw new TelechargementException("Lecture interrompue : " + url, e);
        }
    }

    private static void fermer(HttpResponse<InputStream> reponse) {
        try {
            reponse.body().close();
        } catch (IOException ignoree) {
            // rien à faire : la connexion sera libérée de toute façon
        }
    }
}
