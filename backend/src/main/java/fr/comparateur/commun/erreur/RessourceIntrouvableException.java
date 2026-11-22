package fr.comparateur.commun.erreur;

/**
 * Base des erreurs « la ressource demandée n'existe pas ».
 * Traduite en HTTP 404 par {@link GestionnaireErreurs}.
 */
public abstract class RessourceIntrouvableException extends RuntimeException {

    protected RessourceIntrouvableException(String message) {
        super(message);
    }
}
