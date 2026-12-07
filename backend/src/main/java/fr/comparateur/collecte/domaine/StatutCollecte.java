package fr.comparateur.collecte.domaine;

/** Résultat d'un passage du collecteur sur une source. */
public enum StatutCollecte {
    /** Le texte n'avait jamais été vu : nouvelle version enregistrée. */
    NOUVELLE_VERSION,
    /** Même empreinte que la dernière fois : rien à faire, aucune extraction payée. */
    INCHANGEE,
    /** Téléchargement ou conversion impossible (le message dit pourquoi). */
    ERREUR
}
