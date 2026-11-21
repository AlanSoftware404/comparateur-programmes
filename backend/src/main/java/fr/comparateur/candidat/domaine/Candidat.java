package fr.comparateur.candidat.domaine;

/**
 * Candidat à l'élection. Pour l'instant, données fictives en mémoire.
 *
 * @param programmePublie true si un programme complet a été publié
 */
public record Candidat(String id, String nom, String parti, boolean programmePublie) {}
