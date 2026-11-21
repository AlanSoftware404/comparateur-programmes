package fr.comparateur.extraction.domaine;

import java.util.Locale;
import java.util.Set;

/**
 * Une mesure telle que renvoyée par le LLM.
 *
 * @param theme            thème de classement
 * @param resume           phrase neutre et descriptive
 * @param citation         passage recopié mot pour mot depuis la source
 * @param chiffrageAnnonce coût ou montant annoncé dans le texte, null s'il n'y en a pas
 */
public record Mesure(Theme theme, String resume, String citation, String chiffrageAnnonce) {

    /**
     * Valeurs que les modèles écrivent parfois en texte au lieu d'un vrai null
     * (cas observé avec Haiku : la chaîne "null").
     */
    private static final Set<String> ABSENCES = Set.of(
            "null", "none", "aucun", "aucune", "n/a", "na", "non", "-", "–",
            "non précisé", "non chiffré", "non chiffrée", "pas de chiffrage", "aucun chiffrage");

    /** Copie de la mesure où un chiffrage vide ou du type "null" devient un vrai null. */
    public Mesure avecChiffrageNormalise() {
        return new Mesure(theme, resume, citation, estAbsent(chiffrageAnnonce) ? null : chiffrageAnnonce.strip());
    }

    static boolean estAbsent(String chiffrage) {
        if (chiffrage == null) {
            return true;
        }
        String valeur = chiffrage.strip().replaceAll("[.\"']+$", "").replaceAll("^[\"']+", "")
                .toLowerCase(Locale.FRENCH);
        return valeur.isEmpty() || ABSENCES.contains(valeur);
    }
}
