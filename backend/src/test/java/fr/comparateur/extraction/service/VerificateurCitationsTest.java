package fr.comparateur.extraction.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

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
}
