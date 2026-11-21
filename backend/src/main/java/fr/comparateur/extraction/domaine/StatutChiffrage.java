package fr.comparateur.extraction.domaine;

/** Résultat de la vérification du chiffrage annoncé d'une mesure. */
public enum StatutChiffrage {
    /** Le LLM n'a rattaché aucun montant à cette mesure. */
    AUCUN,
    /** Le montant figure mot pour mot dans la citation vérifiée de cette mesure. */
    VERIFIE,
    /** Le montant n'est pas dans la citation de la mesure : possible mauvaise attribution, à ne pas afficher. */
    NON_VERIFIE
}
