package fr.comparateur.candidat.domaine;

/**
 * Candidat à l'élection, tel qu'exposé par l'API.
 *
 * @param id              slug stable (ex. "candidat-a")
 * @param programmePublie true si au moins un document de ce candidat a été récupéré
 */
public record Candidat(String id, String nom, String parti, boolean programmePublie) {}
