package fr.comparateur.llm.domaine;

import java.math.BigDecimal;

/**
 * Un modèle configuré dans application.yml (comparateur.llm.modeles.*).
 * Prix en dollars US par million de tokens.
 *
 * @param seuilLongContexte au-delà de ce nombre de tokens d'entrée, les prix "long" s'appliquent
 *                          (null si le fournisseur n'a pas de tarif long contexte)
 */
public record ModeleLlm(
        Fournisseur fournisseur,
        String modele,
        BigDecimal prixEntree,
        BigDecimal prixSortie,
        Long seuilLongContexte,
        BigDecimal prixEntreeLong,
        BigDecimal prixSortieLong) {

    public enum Fournisseur { ANTHROPIC, OPENAI }
}
