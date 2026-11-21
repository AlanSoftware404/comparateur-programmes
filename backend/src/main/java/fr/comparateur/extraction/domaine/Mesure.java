package fr.comparateur.extraction.domaine;

/**
 * Une mesure telle que renvoyée par le LLM.
 *
 * @param theme            thème de classement
 * @param resume           phrase neutre et descriptive
 * @param citation         passage recopié mot pour mot depuis la source
 * @param chiffrageAnnonce coût ou montant annoncé dans le texte, null s'il n'y en a pas
 */
public record Mesure(Theme theme, String resume, String citation, String chiffrageAnnonce) {}
