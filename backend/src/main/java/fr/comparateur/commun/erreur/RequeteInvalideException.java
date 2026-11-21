package fr.comparateur.commun.erreur;

/**
 * Base des erreurs dues à une demande incorrecte du client.
 * Traduite en HTTP 400 par {@link GestionnaireErreurs}.
 */
public abstract class RequeteInvalideException extends RuntimeException {

    protected RequeteInvalideException(String message) {
        super(message);
    }
}
