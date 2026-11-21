package fr.comparateur.llm.service;

import java.util.List;

import org.springframework.stereotype.Component;

import fr.comparateur.llm.config.LlmProperties;
import fr.comparateur.llm.domaine.ModeleInconnuException;
import fr.comparateur.llm.domaine.ModeleLlm;

/** Point d'accès unique aux modèles configurés (comparateur.llm.modeles). */
@Component
public class CatalogueModeles {

    private final LlmProperties props;

    public CatalogueModeles(LlmProperties props) {
        this.props = props;
    }

    public List<String> cles() {
        return List.copyOf(props.modeles().keySet());
    }

    public ModeleLlm trouver(String cle) {
        ModeleLlm modele = cle == null ? null : props.modeles().get(cle);
        if (modele == null) {
            throw new ModeleInconnuException(cle, cles());
        }
        return modele;
    }

    /** Plafond de tokens générés par appel, aussi utilisé pour estimer le coût maximum. */
    public int maxTokensSortie() {
        return props.maxTokensSortie();
    }
}
