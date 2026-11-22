package fr.comparateur.llm.config;

import java.util.Map;

import org.springframework.boot.context.properties.ConfigurationProperties;

import fr.comparateur.llm.domaine.ModeleLlm;

/**
 * @param maxTokensSortie       plafond de tokens générés par appel (protège le budget)
 * @param openaiReasoningEffort effort de raisonnement des modèles OpenAI (facturé comme de la sortie)
 * @param modeles               modèles disponibles, par clé courte (ex. "sonnet")
 * @param modeleParDefaut       clé du modèle utilisé quand aucun n'est précisé : gpt-luna en développement,
 *                              gpt-sol avec le profil prod (choix issu du banc d'essai, docs/journal-etude.md)
 */
@ConfigurationProperties("comparateur.llm")
public record LlmProperties(int maxTokensSortie, String openaiReasoningEffort, Map<String, ModeleLlm> modeles,
                            String modeleParDefaut) {}
