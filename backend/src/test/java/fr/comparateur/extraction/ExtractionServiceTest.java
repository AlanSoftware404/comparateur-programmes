package fr.comparateur.extraction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import fr.comparateur.llm.CalculateurCout;
import fr.comparateur.llm.ClientLlm;
import fr.comparateur.llm.LlmProperties;
import fr.comparateur.llm.ModeleLlm;
import fr.comparateur.llm.ReponseLlm;

public class ExtractionServiceTest {

    public static final String TEXTE = """
            Nous créerons 500 maisons de santé pluriprofessionnelles dans les territoires sous-dotés d'ici 2030.
            Le nombre d'élèves par classe sera plafonné à 24 en primaire.""";

    public static final LlmProperties PROPS = new LlmProperties(32000, "low", Map.of("test",
            new ModeleLlm(ModeleLlm.Fournisseur.ANTHROPIC, "modele-test",
                    new BigDecimal("2.00"), new BigDecimal("10.00"), null, null, null)));

    /** LLM simulé : une mesure fidèle au texte, une mesure dont la citation est inventée. */
    public static final ClientLlm LLM_SIMULE = new ClientLlm() {
        @Override
        @SuppressWarnings("unchecked")
        public <T> ReponseLlm<T> appeler(ModeleLlm modele, String instructions, String texte, Class<T> type) {
            var extraction = new ExtractionLlm(List.of(
                    new Mesure(Theme.SANTE, "Création de 500 maisons de santé d'ici 2030.",
                            "Nous créerons 500 maisons de santé pluriprofessionnelles dans les territoires sous-dotés d'ici 2030.",
                            null),
                    new Mesure(Theme.EDUCATION, "Plafonnement des classes de primaire.",
                            "Le nombre d'élèves par classe sera plafonné à 20 en primaire.", null)));
            return new ReponseLlm<>((T) extraction, 1_000, 500);
        }
    };

    private final ExtractionService service = new ExtractionService(
            LLM_SIMULE, new VerificateurCitations(), new CalculateurCout(), PROPS);

    @Test
    void verifieChaqueCitationEtCalculeLesMetriques() {
        ResultatExtraction resultat = service.extraire(TEXTE, "test");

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
        assertThatThrownBy(() -> service.extraire(TEXTE, "gpt-99"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Modèle inconnu");
    }

    @Test
    void refuseUnTexteVide() {
        assertThatThrownBy(() -> service.extraire("  ", "test")).isInstanceOf(IllegalArgumentException.class);
    }
}
