package fr.comparateur.llm.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import fr.comparateur.llm.domaine.ModeleLlm;

class CalculateurCoutTest {

    private final CalculateurCout calculateur = new CalculateurCout();

    private static final ModeleLlm SONNET = new ModeleLlm(ModeleLlm.Fournisseur.ANTHROPIC, "claude-sonnet-5-5",
            new BigDecimal("2.00"), new BigDecimal("10.00"), null, null, null);

    private static final ModeleLlm HAIKU = new ModeleLlm(ModeleLlm.Fournisseur.ANTHROPIC, "claude-haiku-5-5",
            new BigDecimal("0.10"), new BigDecimal("0.50"), 100_000L, new BigDecimal("0.50"), new BigDecimal("2.50"));

    @Test
    void calculeLeCoutStandard() {
        // 100 000 × 2 $/M + 20 000 × 10 $/M = 0,20 + 0,20
        assertThat(calculateur.coutUsd(SONNET, 100_000, 20_000)).isEqualByComparingTo("0.40");
    }

    @Test
    void appliqueLeTarifLongContexteAuDelaDuSeuil() {
        assertThat(calculateur.coutUsd(HAIKU, 100_000, 20_000)).isEqualByComparingTo("0.02");
        // 120 000 × 0,50 $/M + 20 000 × 2,50 $/M = 0,06 + 0,05
        assertThat(calculateur.coutUsd(HAIKU, 120_000, 20_000)).isEqualByComparingTo("0.11");
    }
}
