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
        if (props.modeleParDefaut() != null && !props.modeles().containsKey(props.modeleParDefaut())) {
            // échoue au démarrage plutôt qu'au premier appel
            throw new IllegalStateException("comparateur.llm.modele-par-defaut inconnu : " + props.modeleParDefaut()
                    + ". Disponibles : " + props.modeles().keySet());
        }
    }

    /** La clé demandée, ou celle du modèle par défaut si aucune n'est précisée. */
    public String resoudre(String cle) {
        if (cle != null && !cle.isBlank()) {
            return cle;
        }
        if (props.modeleParDefaut() == null) {
            throw new ModeleInconnuException("(aucun modèle précisé ni configuré par défaut)", cles());
        }
        return props.modeleParDefaut();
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
