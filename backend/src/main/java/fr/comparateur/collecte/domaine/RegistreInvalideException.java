package fr.comparateur.collecte.domaine;

import fr.comparateur.commun.erreur.RequeteInvalideException;

/** Source absente du registre, ou décrite de façon incomplète (URL manquante…). */
public class RegistreInvalideException extends RequeteInvalideException {

    public RegistreInvalideException(String message) {
        super(message);
    }
}
