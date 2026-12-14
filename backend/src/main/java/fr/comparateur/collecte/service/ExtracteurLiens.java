package fr.comparateur.collecte.service;

import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Component;

import fr.comparateur.collecte.domaine.LienSommaire;

/**
 * Trouve, dans une page de sommaire, les liens vers les pages du même document.
 *
 * Règle simple et prévisible : on ne suit que les liens du même site situés SOUS l'adresse du sommaire
 * (sommaire /programme/livre/ → /programme/livre/introduction, /programme/livre/partie/chapitre1…).
 * Menus, réseaux sociaux, boutique, autres rubriques : ignorés. Un seul niveau, pas d'exploration du site.
 * L'ordre du sommaire est conservé, chaque page n'est prise qu'une fois.
 */
@Component
public class ExtracteurLiens {

    public List<LienSommaire> liens(byte[] page, String urlSommaire) {
        URI sommaire = sansFragmentNiRequete(URI.create(urlSommaire));
        String prefixe = sommaire.getPath().endsWith("/") ? sommaire.getPath() : sommaire.getPath() + "/";
        Document document = Jsoup.parse(new String(page, StandardCharsets.UTF_8), sommaire.toString());

        Map<String, String> trouves = new LinkedHashMap<>(); // url → titre, dans l'ordre du sommaire
        for (Element lien : document.select("a[href]")) {
            URI cible = versUri(lien.absUrl("href"));
            if (cible == null || !sommaire.getHost().equalsIgnoreCase(cible.getHost())) {
                continue;
            }
            String chemin = cible.getPath() == null ? "" : cible.getPath();
            String cheminSansSlash = chemin.endsWith("/") ? chemin.substring(0, chemin.length() - 1) : chemin;
            if (!chemin.startsWith(prefixe) || (cheminSansSlash + "/").equals(prefixe)) {
                continue; // hors du document, ou le sommaire lui-même
            }
            // une même page peut être liée avec et sans « / » final : une seule entrée (le site redirige au besoin)
            String url = cible.getScheme() + "://" + cible.getRawAuthority() + cheminSansSlash;
            String titre = lien.text().strip();
            if (!trouves.containsKey(url) || (trouves.get(url).isEmpty() && !titre.isEmpty())) {
                trouves.put(url, titre);
            }
        }
        return trouves.entrySet().stream()
                .map(e -> new LienSommaire(e.getKey(), e.getValue().isEmpty() ? dernierSegment(e.getKey()) : e.getValue()))
                .toList();
    }

    private static URI versUri(String adresse) {
        if (adresse == null || adresse.isBlank() || !adresse.startsWith("http")) {
            return null;
        }
        try {
            return sansFragmentNiRequete(new URI(adresse));
        } catch (URISyntaxException e) {
            return null;
        }
    }

    private static URI sansFragmentNiRequete(URI uri) {
        try {
            return new URI(uri.getScheme(), uri.getAuthority(), uri.getPath(), null, null);
        } catch (URISyntaxException e) {
            return uri;
        }
    }

    private static String dernierSegment(String url) {
        String sansSlash = url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
        return sansSlash.substring(sansSlash.lastIndexOf('/') + 1);
    }
}
