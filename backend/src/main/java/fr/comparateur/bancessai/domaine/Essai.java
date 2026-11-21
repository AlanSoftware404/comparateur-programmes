package fr.comparateur.bancessai.domaine;

import fr.comparateur.extraction.domaine.Metriques;

/** Un appel d'extraction du banc d'essai ; metriques est null si l'appel a échoué. */
public record Essai(String fichier, String modele, int repetition, Metriques metriques, String erreur) {

    public static Essai reussi(String fichier, String modele, int repetition, Metriques metriques) {
        return new Essai(fichier, modele, repetition, metriques, null);
    }

    public static Essai echoue(String fichier, String modele, int repetition, String erreur) {
        return new Essai(fichier, modele, repetition, null, erreur);
    }

    public boolean estReussi() {
        return metriques != null;
    }
}
