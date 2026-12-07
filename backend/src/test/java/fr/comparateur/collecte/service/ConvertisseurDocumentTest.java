package fr.comparateur.collecte.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;

import fr.comparateur.collecte.domaine.ConversionException;
import fr.comparateur.source.domaine.TypeDocument;

class ConvertisseurDocumentTest {

    private final ConvertisseurDocument convertisseur = new ConvertisseurDocument();

    @Test
    void extraitLeTexteDUnPdfPageParPage() throws IOException {
        byte[] pdf = pdf("Nous créerons 500 maisons de santé d'ici 2030.", "Le nombre d'élèves par classe sera plafonné.");

        String texte = convertisseur.convertir(pdf, TypeDocument.PDF, "application/pdf");

        assertThat(texte).contains("Nous créerons 500 maisons de santé d'ici 2030.");
        assertThat(texte).contains("Le nombre d'élèves par classe sera plafonné.");
        assertThat(texte.chars().filter(c -> c == ConvertisseurDocument.SAUT_DE_PAGE)).hasSize(2);
    }

    @Test
    void refuseUnePageDErreurALaPlaceDuPdf() {
        byte[] html = "<html><body>Accès refusé</body></html>".getBytes(StandardCharsets.UTF_8);

        assertThatThrownBy(() -> convertisseur.convertir(html, TypeDocument.PDF, "text/html"))
                .isInstanceOf(ConversionException.class)
                .hasMessageContaining("annonce un PDF");
    }

    @Test
    void gardeLeContenuDUnePageWebSansLeMenu() {
        String page = """
                <html><head><title>Programme</title><script>var x = 1;</script></head>
                <body>
                  <nav><ul><li>Accueil</li><li>Faire un don</li></ul></nav>
                  <main>
                    <h1>Notre programme</h1>
                    <p>Nous créerons 500 maisons de santé d'ici 2030.</p>
                    <ul><li><p>Plafonner les classes à 24 élèves.</p></li></ul>
                  </main>
                  <footer>Mentions légales</footer>
                </body></html>""";

        String texte = convertisseur.convertir(page.getBytes(StandardCharsets.ISO_8859_1), TypeDocument.HTML,
                "text/html; charset=ISO-8859-1");

        assertThat(texte).contains("Notre programme", "Nous créerons 500 maisons de santé d'ici 2030.",
                "Plafonner les classes à 24 élèves.");
        assertThat(texte).doesNotContain("Faire un don", "Mentions légales", "var x");
        assertThat(texte.lines().filter(l -> l.contains("Plafonner"))).hasSize(1); // <p> dans <li> : pas en double
    }

    private static byte[] pdf(String... pages) throws IOException {
        try (PDDocument document = new PDDocument(); ByteArrayOutputStream sortie = new ByteArrayOutputStream()) {
            for (String contenu : pages) {
                PDPage page = new PDPage();
                document.addPage(page);
                try (PDPageContentStream flux = new PDPageContentStream(document, page)) {
                    flux.beginText();
                    flux.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                    flux.newLineAtOffset(50, 700);
                    flux.showText(contenu);
                    flux.endText();
                }
            }
            document.save(sortie);
            return sortie.toByteArray();
        }
    }
}
