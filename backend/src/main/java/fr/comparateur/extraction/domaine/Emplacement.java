package fr.comparateur.extraction.domaine;

/**
 * Position d'une citation dans le texte source normalisé (indices de caractères, fin exclue).
 * Sert à regrouper les citations qui portent sur le même passage.
 */
public record Emplacement(int debut, int fin) {

    public boolean chevauche(Emplacement autre) {
        return debut < autre.fin && autre.debut < fin;
    }
}
