package fr.comparateur.llm.client;

import fr.comparateur.llm.domaine.ModeleLlm;
import fr.comparateur.llm.domaine.ReponseLlm;

/**
 * Abstraction des appels LLM : le service d'extraction ne connaît ni Anthropic ni OpenAI,
 * et les tests peuvent fournir une implémentation simulée.
 */
public interface ClientLlm {

    <T> ReponseLlm<T> appeler(ModeleLlm modele, String instructions, String texte, Class<T> typeSortie);
}
