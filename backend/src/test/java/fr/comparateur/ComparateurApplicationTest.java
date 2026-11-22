package fr.comparateur;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import fr.comparateur.extraction.service.ExtractionService;
import fr.comparateur.llm.service.CatalogueModeles;

/** Vérifie que le contexte complet démarre (deux fournisseurs LLM, config des modèles) sans clé API réelle. */
@SpringBootTest(properties = {
        "spring.ai.anthropic.api-key=cle-de-test",
        "spring.ai.openai.api-key=cle-de-test"
})
class ComparateurApplicationTest {

    @Autowired
    ExtractionService extractionService;

    @Test
    void leContexteDemarreAvecLesQuatreModeles() {
        assertThat(extractionService.modelesDisponibles())
                .containsExactlyInAnyOrder("sonnet", "haiku", "gpt-sol", "gpt-luna");
    }

    @Test
    void leModeleParDefautEnDeveloppementEstGptLuna(@Autowired CatalogueModeles catalogue) {
        assertThat(catalogue.resoudre(null)).isEqualTo("gpt-luna");
    }
}
