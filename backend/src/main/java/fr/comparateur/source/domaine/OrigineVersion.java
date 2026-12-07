package fr.comparateur.source.domaine;

/** D'où vient le texte d'une version de source. */
public enum OrigineVersion {
    /** Importé depuis un banc d'essai (texte converti à la main). */
    IMPORT,
    /** Téléchargé par le collecteur depuis l'URL officielle. */
    TELECHARGEMENT,
    /** Plan B : fichier déposé dans donnees/programmes/ quand le site bloque le téléchargement. */
    FICHIER_LOCAL
}
