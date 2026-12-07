package fr.comparateur.collecte.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import fr.comparateur.collecte.domaine.TexteNettoye;

class NettoyeurTexteTest {

    private final NettoyeurTexte nettoyeur = new NettoyeurTexte();

    /** Quatre pages avec un en-tête et un pied de page répétés, comme dans un PDF de programme. */
    private static String page(int numero, String corps) {
        return "Programme fictif — Parti fictif 1\n" + corps + "\nPage " + numero + " / 4\n" + numero + "\f";
    }

    @Test
    void retireEnTetesPiedsEtNumerosDePage() {
        TexteNettoye resultat = nettoyeur.nettoyer(page(1, "Nous créerons 500 maisons de santé.")
                + page(2, "Le nombre d'élèves par classe sera plafonné.")
                + page(3, "Les transports seront gratuits.")
                + page(4, "La retraite sera revalorisée."));

        assertThat(resultat.texte()).doesNotContain("Programme fictif —").doesNotContain("Page ");
        assertThat(resultat.texte()).contains("Nous créerons 500 maisons de santé.", "La retraite sera revalorisée.");
        assertThat(resultat.lignesRetirees()).contains("Programme fictif — Parti fictif 1", "Page 2 / 4", "3");
    }

    @Test
    void neRetireJamaisUnChiffrageMemeRepete() {
        String encadre = "Coût total : 12 milliards d'euros";
        TexteNettoye resultat = nettoyeur.nettoyer(page(1, "A.\n" + encadre) + page(2, "B.\n" + encadre)
                + page(3, "C.\n" + encadre) + page(4, "D.\n" + encadre));

        assertThat(resultat.texte()).contains(encadre);
        assertThat(resultat.lignesRetirees()).doesNotContain(encadre);
    }

    @Test
    void gardeLesCellulesDeTableauAuMilieuDesPages() {
        // un montant seul répété au milieu de chaque page : c'est une cellule de tableau, pas un en-tête
        TexteNettoye resultat = nettoyeur.nettoyer(page(1, "Mesure A\nPLF 2027\n12\nMesure B")
                + page(2, "Mesure C\nPLF 2027\n12\nMesure D") + page(3, "Mesure E\nPLF 2027\n12\nMesure F")
                + page(4, "Mesure G\nPLF 2027\n12\nMesure H"));

        assertThat(resultat.texte().lines().filter("PLF 2027"::equals)).hasSize(4);
        assertThat(resultat.texte().lines().filter("12"::equals)).hasSize(4);
    }

    @Test
    void recolleLesMotsCoupesEtNormaliseLesCaracteres() {
        TexteNettoye resultat = nettoyeur.nettoyer("Une politique écono-\nmique ambitieuse : ﬁnancement public.");

        assertThat(resultat.texte()).contains("économique ambitieuse : financement public.");
    }

    @Test
    void neRecollePasUnNomCompose() {
        assertThat(nettoyeur.nettoyer("Rendez-vous à Saint-\nDenis.").texte()).contains("Saint-\nDenis");
    }

    @Test
    void retireLesTitresCourantsDeSectionEtRecolleUnMotCoupeParUnSautDePage() {
        // cas réel : titre courant propre à chaque section, mot coupé juste avant le changement de page
        TexteNettoye resultat = nettoyeur.nettoyer("""
                Introduction du programme fictif.
                1 - Répondre aux urgences
                Il faut protéger les pa-
                1 - Répondre aux urgences
                tients et les soignants.
                2 - Dégager des ressources
                Une première mesure.
                2 - Dégager des ressources
                Une seconde mesure.
                """);

        assertThat(resultat.texte()).doesNotContain("Répondre aux urgences", "Dégager des ressources");
        assertThat(resultat.texte()).contains("Il faut protéger les patients et les soignants.");
    }
}
