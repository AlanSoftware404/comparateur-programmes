package fr.comparateur.collecte.domaine;

/**
 * @param nouvelleVersion vrai si ce texte n'avait jamais été enregistré pour cette source
 * @param dejaImporte     vrai si la même extraction (même texte, modèle, prompt) existait déjà : rien n'a été ajouté
 */
public record ResultatImport(String candidat, String source, Long versionSourceId, Long extractionId,
                             int nbMesures, boolean nouvelleVersion, boolean dejaImporte) {}
