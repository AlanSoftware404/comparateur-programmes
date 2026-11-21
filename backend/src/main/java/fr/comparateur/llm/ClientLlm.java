package fr.comparateur.llm;

/**
 * Abstraction des appels LLM : le service d'extraction ne connaît ni Anthropic ni OpenAI,
 * et les tests peuvent fournir une implémentation simulée.
 */
public interface ClientLlm {

    <T> ReponseLlm<T> appeler(ModeleLlm modele, String instructions, String texte, Class<T> typeSortie);
}
