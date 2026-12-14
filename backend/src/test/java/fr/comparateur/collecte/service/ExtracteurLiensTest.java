package fr.comparateur.collecte.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

import fr.comparateur.collecte.domaine.LienSommaire;

class ExtracteurLiensTest {

    private final ExtracteurLiens extracteur = new ExtracteurLiens();

    @Test
    void neGardeQueLesPagesSousLAdresseDuSommaireDansLOrdre() {
        String page = """
                <html><body>
                <header><a href="https://parti-fictif.example/">Accueil</a>
                  <a href="/programme/livre/partie1/chapitre1">Chapitre 1 : Santé</a></header>
                <a href="/programme/commander/">Acheter le livre</a>
                <a href="https://reseau-social.example/partage">Partager</a>
                <a href="/programme/livre/">Sommaire</a>
                <a href="introduction">Introduction</a>
                <a href="/programme/livre/partie1/chapitre1/?ref=menu#haut"></a>
                <a href="https://parti-fictif.example/programme/livre/partie1/chapitre2">Chapitre 2 : École</a>
                <a href="mailto:contact@parti-fictif.example">Contact</a>
                </body></html>""";

        var liens = extracteur.liens(page.getBytes(StandardCharsets.UTF_8),
                "https://parti-fictif.example/programme/livre/");

        assertThat(liens).containsExactly(
                new LienSommaire("https://parti-fictif.example/programme/livre/partie1/chapitre1", "Chapitre 1 : Santé"),
                new LienSommaire("https://parti-fictif.example/programme/livre/introduction", "Introduction"),
                new LienSommaire("https://parti-fictif.example/programme/livre/partie1/chapitre2", "Chapitre 2 : École"));
    }
}
