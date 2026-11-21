package fr.comparateur.bancessai.api;

import java.util.List;

import fr.comparateur.bancessai.domaine.ParametresBancEssai;

/**
 * Corps de POST /api/banc-essai.
 *
 * @param simulation si vrai, n'appelle aucun LLM et renvoie seulement l'estimation du coût
 */
public record DemandeBancEssai(List<String> fichiers, List<String> modeles, Integer repetitions, Boolean simulation) {

    boolean estSimulation() {
        return Boolean.TRUE.equals(simulation);
    }

    ParametresBancEssai versParametres() {
        return new ParametresBancEssai(fichiers, modeles, repetitions);
    }
}
