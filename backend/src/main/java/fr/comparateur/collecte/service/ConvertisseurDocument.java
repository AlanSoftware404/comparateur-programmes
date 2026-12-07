package fr.comparateur.collecte.service;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Component;

import fr.comparateur.collecte.domaine.ConversionException;
import fr.comparateur.source.domaine.TypeDocument;

/**
 * Transforme un document officiel en texte brut, sans IA.
 *
 * - PDF : couche texte extraite par PDFBox, une page par bloc séparé par un saut de page (\f),
 *   ce qui permet ensuite de repérer les en-têtes et pieds de page répétés.
 * - HTML : jsoup garde les titres, paragraphes, listes et tableaux du contenu principal,
 *   et retire menus, scripts, bandeaux et pieds de page.
 */
@Component
public class ConvertisseurDocument {

    public static final char SAUT_DE_PAGE = '\f';

    private static final int MIN_CARACTERES_PAR_PAGE = 50;
    private static final String BLOCS_HTML = "h1, h2, h3, h4, h5, h6, p, li, blockquote, th, td, dt, dd";
    private static final Pattern CHARSET = Pattern.compile("charset=([\\w-]+)", Pattern.CASE_INSENSITIVE);

    public String convertir(byte[] contenu, TypeDocument type, String typeContenu) {
        verifierFormat(contenu, type);
        return switch (type) {
            case PDF -> depuisPdf(contenu);
            case HTML -> depuisHtml(contenu, encodage(typeContenu));
            case TEXTE -> new String(contenu, encodage(typeContenu));
        };
    }

    /** Un site renvoie parfois une page d'erreur HTML à la place du PDF attendu : on refuse plutôt que d'analyser n'importe quoi. */
    private static void verifierFormat(byte[] contenu, TypeDocument type) {
        boolean estPdf = contenu.length >= 5 && new String(contenu, 0, 5, StandardCharsets.US_ASCII).equals("%PDF-");
        if (type == TypeDocument.PDF && !estPdf) {
            throw new ConversionException("Le registre annonce un PDF mais le site a renvoyé autre chose "
                    + "(page d'erreur, connexion requise ?).");
        }
        if (type != TypeDocument.PDF && estPdf) {
            throw new ConversionException("Le site a renvoyé un PDF alors que le registre annonce " + type + ".");
        }
    }

    private static String depuisPdf(byte[] contenu) {
        try (PDDocument pdf = Loader.loadPDF(contenu)) {
            PDFTextStripper extracteur = new PDFTextStripper();
            extracteur.setSortByPosition(true); // ordre de lecture visuel, utile pour les mises en page en colonnes
            extracteur.setPageEnd(String.valueOf(SAUT_DE_PAGE));
            String texte = extracteur.getText(pdf);
            if (texte.strip().length() < MIN_CARACTERES_PAR_PAGE * Math.max(1, pdf.getNumberOfPages()) / 4) {
                throw new ConversionException("Presque aucun texte dans ce PDF (" + pdf.getNumberOfPages()
                        + " pages) : c'est sans doute un scan, il faudrait de la reconnaissance de caractères.");
            }
            return texte;
        } catch (IOException e) {
            throw new ConversionException("PDF illisible : " + e.getMessage(), e);
        }
    }

    private static String depuisHtml(byte[] contenu, Charset encodage) {
        Document page = Jsoup.parse(new String(contenu, encodage));
        page.select("script, style, noscript, nav, header, footer, aside, form, iframe, svg, button").remove();
        Element racine = page.selectFirst("main, article, [role=main]");
        if (racine == null) {
            racine = page.body();
        }
        StringBuilder texte = new StringBuilder();
        for (Element bloc : racine.select(BLOCS_HTML)) {
            if (bloc.parents().stream().anyMatch(parent -> parent.is(BLOCS_HTML))) {
                continue; // déjà pris avec son bloc parent (ex. un <p> dans un <li>)
            }
            String ligne = bloc.text().strip();
            if (!ligne.isEmpty()) {
                texte.append(ligne).append(bloc.is("h1, h2, h3, h4, h5, h6, p") ? "\n\n" : "\n");
            }
        }
        if (texte.isEmpty()) {
            throw new ConversionException("Aucun texte trouvé dans la page web.");
        }
        return texte.toString();
    }

    private static Charset encodage(String typeContenu) {
        if (typeContenu != null) {
            Matcher m = CHARSET.matcher(typeContenu);
            if (m.find() && Charset.isSupported(m.group(1))) {
                return Charset.forName(m.group(1));
            }
        }
        return StandardCharsets.UTF_8;
    }
}
