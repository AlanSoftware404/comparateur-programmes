package fr.comparateur.extraction.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

import fr.comparateur.extraction.domaine.MesureVerifiee;
import fr.comparateur.extraction.domaine.Metriques;
import fr.comparateur.extraction.domaine.ResultatExtraction;
import fr.comparateur.extraction.domaine.TexteInvalideException;
import fr.comparateur.llm.domaine.ModeleInconnuException;
import fr.comparateur.llm.service.CalculateurCout;
import fr.comparateur.support.DonneesDeTest;

class ExtractionServiceTest {

    private final ExtractionService service = new ExtractionService(
            DonneesDeTest.LLM_SIMULE, DonneesDeTest.catalogue(), new VerificateurCitations(), new CalculateurCout());

    @Test
    void verifieChaqueCitationEtCalculeLesMetriques() {
        ResultatExtraction resultat = service.extraire(DonneesDeTest.TEXTE, "test");

        assertThat(resultat.mesures()).extracting(MesureVerifiee::citationVerifiee).containsExactly(true, false);
        Metriques m = resultat.metriques();
        assertThat(m.nbMesures()).isEqualTo(2);
        assertThat(m.nbCitationsVerifiees()).isEqualTo(1);
        assertThat(m.tauxVerification()).isEqualTo(0.5);
        // 1 000 × 2 $/M + 500 × 10 $/M = 0,002 + 0,005
        assertThat(m.coutUsd()).isEqualByComparingTo("0.007");
    }

    @Test
    void refuseUnModeleInconnu() {
        assertThatThrownBy(() -> service.extraire(DonneesDeTest.TEXTE, "gpt-99"))
                .isInstanceOf(ModeleInconnuException.class)
                .hasMessageContaining("Modèle inconnu");
    }

    @Test
    void refuseUnTexteVide() {
        assertThatThrownBy(() -> service.extraire("  ", "test")).isInstanceOf(TexteInvalideException.class);
    }
}
