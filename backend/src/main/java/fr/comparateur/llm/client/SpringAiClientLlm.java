package fr.comparateur.llm.client;

import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ResponseEntity;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.stereotype.Component;

import fr.comparateur.llm.config.LlmProperties;
import fr.comparateur.llm.domaine.ModeleLlm;
import fr.comparateur.llm.domaine.ReponseLlm;

/**
 * Implémentation Spring AI : un ChatClient par fournisseur, le modèle exact étant choisi
 * à chaque appel. Sortie structurée native du fournisseur + validation du schéma
 * (Spring AI relance automatiquement si le JSON ne respecte pas le schéma).
 */
@Component
public class SpringAiClientLlm implements ClientLlm {

    private final ChatClient anthropic;
    private final ChatClient openai;
    private final LlmProperties props;

    public SpringAiClientLlm(AnthropicChatModel anthropicModel, OpenAiChatModel openAiModel, LlmProperties props) {
        this.anthropic = ChatClient.create(anthropicModel);
        this.openai = ChatClient.create(openAiModel);
        this.props = props;
    }

    @Override
    public <T> ReponseLlm<T> appeler(ModeleLlm modele, String instructions, String texte, Class<T> typeSortie) {
        ChatClient client = modele.fournisseur() == ModeleLlm.Fournisseur.ANTHROPIC ? anthropic : openai;

        ResponseEntity<ChatResponse, T> reponse = client.prompt()
                .options(options(modele))
                .system(instructions)
                .user(texte)
                .call()
                .responseEntity(typeSortie, spec -> spec.useProviderStructuredOutput().validateSchema());

        Usage usage = reponse.response().getMetadata().getUsage();
        return new ReponseLlm<>(reponse.entity(), valeur(usage.getPromptTokens()), valeur(usage.getCompletionTokens()));
    }

    private ChatOptions.Builder<?> options(ModeleLlm modele) {
        return switch (modele.fournisseur()) {
            case ANTHROPIC -> AnthropicChatOptions.builder()
                    .model(modele.modele())
                    .maxTokens(props.maxTokensSortie());
            case OPENAI -> OpenAiChatOptions.builder()
                    .model(modele.modele())
                    .maxCompletionTokens(props.maxTokensSortie())
                    .reasoningEffort(props.openaiReasoningEffort());
        };
    }

    private static long valeur(Integer i) {
        return i == null ? 0 : i;
    }
}
