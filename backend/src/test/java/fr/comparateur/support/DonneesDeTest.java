package fr.comparateur.support;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import fr.comparateur.extraction.domaine.ExtractionLlm;
import fr.comparateur.extraction.domaine.Mesure;
import fr.comparateur.extraction.domaine.Theme;
import fr.comparateur.llm.client.ClientLlm;
import fr.comparateur.llm.config.LlmProperties;
import fr.comparateur.llm.domaine.ModeleLlm;
import fr.comparateur.llm.domaine.ReponseLlm;
import fr.comparateur.llm.service.CatalogueModeles;

/** Données et doublures partagées par les tests : aucun appel réel à un LLM. */
public final class DonneesDeTest {

    private DonneesDeTest() {}

    public static final String TEXTE = """
            Nous créerons 500 maisons de santé pluriprofessionnelles dans les territoires sous-dotés d'ici 2030.
            Le nombre d'élèves par classe sera plafonné à 24 en primaire.""";

    /** Un seul modèle "test" à 2 $ / 10 $ par million de tokens. */
    public static final LlmProperties PROPS = new LlmProperties(32000, "low", Map.of("test",
            new ModeleLlm(ModeleLlm.Fournisseur.ANTHROPIC, "modele-test",
                    new BigDecimal("2.00"), new BigDecimal("10.00"), null, null, null)), "test");

    public static CatalogueModeles catalogue() {
        return new CatalogueModeles(PROPS);
    }

    /** LLM simulé : une mesure fidèle au texte, une mesure dont la citation est inventée. 1 000 / 500 tokens. */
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
}
