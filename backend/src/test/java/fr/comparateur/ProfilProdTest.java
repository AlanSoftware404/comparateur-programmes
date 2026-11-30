package fr.comparateur;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import fr.comparateur.llm.service.CatalogueModeles;
import fr.comparateur.support.BaseDeDonneesDeTest;

/** Le profil prod bascule l'extraction sur le modèle retenu par le banc d'essai. */
@SpringBootTest(properties = {
        "spring.ai.anthropic.api-key=cle-de-test",
        "spring.ai.openai.api-key=cle-de-test"
})
@Import(BaseDeDonneesDeTest.class)
@ActiveProfiles("prod")
class ProfilProdTest {

    @Autowired
    CatalogueModeles catalogue;

    @Test
    void enProductionLeModeleParDefautEstGptSol() {
        assertThat(catalogue.resoudre(null)).isEqualTo("gpt-sol");
    }
}
