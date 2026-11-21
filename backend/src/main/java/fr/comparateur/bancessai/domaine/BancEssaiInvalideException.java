package fr.comparateur.bancessai.domaine;

import fr.comparateur.commun.erreur.RequeteInvalideException;

/** Paramètres de banc d'essai incorrects : fichier introuvable, nombre de répétitions hors limites… */
public class BancEssaiInvalideException extends RequeteInvalideException {

    public BancEssaiInvalideException(String message) {
        super(message);
    }
}
