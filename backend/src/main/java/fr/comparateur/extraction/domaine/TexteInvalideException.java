package fr.comparateur.extraction.domaine;

import fr.comparateur.commun.erreur.RequeteInvalideException;

/** Texte de programme vide ou trop long pour être traité en un seul appel. */
public class TexteInvalideException extends RequeteInvalideException {

    public TexteInvalideException(String message) {
        super(message);
    }
}
