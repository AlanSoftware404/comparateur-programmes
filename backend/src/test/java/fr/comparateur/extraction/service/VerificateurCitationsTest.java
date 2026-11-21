package fr.comparateur.extraction.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import fr.comparateur.extraction.domaine.StatutChiffrage;

class VerificateurCitationsTest {

    private final VerificateurCitations verificateur = new VerificateurCitations();

    private static final String SOURCE = """
            Nous augmenterons le salaire minimum de 5 % dès la première année du mandat.
            Les heures supplémentaires seront exonérées d'impôt sur le revenu
            jusqu'à 5 000 euros par an.""";

    @Test
    void accepteUneCitationExacte() {
        assertThat(verificateur.estPresente(
                "Nous augmenterons le salaire minimum de 5 % dès la première année du mandat.", SOURCE)).isTrue();
    }

    @Test
    void tolereLesDifferencesTypographiques() {
        // apostrophe typographique, retour à la ligne remplacé par un espace, majuscule, guillemets autour
        assertThat(verificateur.estPresente(
                "« Les heures supplémentaires seront exonérées d’impôt sur le revenu jusqu’à 5 000 euros par an »",
                SOURCE)).isTrue();
    }

    @Test
    void tolereLesPointsDeSuspensionAuxBords() {
        assertThat(verificateur.estPresente("...le salaire minimum de 5 % dès la première année…", SOURCE)).isTrue();
    }

    @Test
    void rejetteUnMotChange() {
        assertThat(verificateur.estPresente(
                "Nous augmenterons le salaire minimum de 10 % dès la première année du mandat.", SOURCE)).isFalse();
    }

    @Test
    void rejetteDeuxPassagesFusionnes() {
        assertThat(verificateur.estPresente(
                "le salaire minimum de 5 %, les heures supplémentaires seront exonérées", SOURCE)).isFalse();
    }

    @Test
    void rejetteUneCitationTropCourte() {
        assertThat(verificateur.estPresente("salaire minimum", SOURCE)).isFalse();
    }

    @Test
    void rejetteNull() {
        assertThat(verificateur.estPresente(null, SOURCE)).isFalse();
    }

    // --- Chiffrages ---

    private static final String CITATION_HEURES_SUP =
            "Les heures supplémentaires seront exonérées d'impôt sur le revenu jusqu'à 5 000 euros par an, "
                    + "pour un coût estimé à 1,2 milliard d'euros.";

    @Test
    void sansChiffrageLeStatutEstAucun() {
        assertThat(verificateur.statutChiffrage(null, CITATION_HEURES_SUP, true)).isEqualTo(StatutChiffrage.AUCUN);
        assertThat(verificateur.statutChiffrage("  ", CITATION_HEURES_SUP, true)).isEqualTo(StatutChiffrage.AUCUN);
    }

    @Test
    void verifieUnChiffragePresentDansSaCitation() {
        assertThat(verificateur.statutChiffrage("pour un coût estimé à 1,2 milliard d’euros", CITATION_HEURES_SUP, true))
                .isEqualTo(StatutChiffrage.VERIFIE);
    }

    @Test
    void rejetteUnChiffrageRattacheAUneAutreMesure() {
        // Cas réel observé avec Haiku : le coût des heures supplémentaires reporté sur le salaire minimum
        String citationSalaire = "Nous augmenterons le salaire minimum de 5 % dès la première année du mandat.";
        assertThat(verificateur.statutChiffrage("pour un coût estimé à 1,2 milliard d'euros", citationSalaire, true))
                .isEqualTo(StatutChiffrage.NON_VERIFIE);
    }

    @Test
    void rejetteUnChiffrageDontLaCitationNEstPasVerifiee() {
        assertThat(verificateur.statutChiffrage("1,2 milliard d'euros", CITATION_HEURES_SUP, false))
                .isEqualTo(StatutChiffrage.NON_VERIFIE);
    }
}
