package fr.comparateur.collecte.client;

/** Échec de téléchargement : site injoignable, code HTTP d'erreur, document trop volumineux. */
public class TelechargementException extends RuntimeException {

    public TelechargementException(String message) {
        super(message);
    }

    public TelechargementException(String message, Throwable cause) {
        super(message, cause);
    }
}
