package fr.comparateur.collecte.api;

/**
 * Corps de POST /api/collecte/import-banc-essai.
 *
 * @param versionPrompt facultatif ; obligatoire seulement pour les rapports qui ne l'enregistraient pas encore
 */
public record DemandeImport(String dossier, String fichier, String modele, Integer repetition, String versionPrompt) {}
