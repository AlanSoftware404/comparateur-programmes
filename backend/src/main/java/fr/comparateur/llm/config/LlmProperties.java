package fr.comparateur.llm.config;

import java.util.Map;

import org.springframework.boot.context.properties.ConfigurationProperties;

import fr.comparateur.llm.domaine.ModeleLlm;

/**
 * @param maxTokensSortie       plafond de tokens générés par appel (protège le budget)
 * @param openaiReasoningEffort effort de raisonnement des modèles OpenAI (facturé comme de la sortie)
 * @param modeles               modèles disponibles, par clé courte (ex. "sonnet")
 */
@ConfigurationProperties("comparateur.llm")
public record LlmProperties(int maxTokensSortie, String openaiReasoningEffort, Map<String, ModeleLlm> modeles) {}
