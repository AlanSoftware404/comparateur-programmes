package fr.comparateur.extraction.api;

/** Corps de POST /api/extraction. modele est facultatif : sans lui, le modèle par défaut est utilisé. */
public record DemandeExtraction(String texte, String modele) {}
