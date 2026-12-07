package fr.comparateur.collecte.domaine;

/** Le document téléchargé ne peut pas être converti en texte (format inattendu, PDF scanné, page vide…). */
public class ConversionException extends RuntimeException {

    public ConversionException(String message) {
        super(message);
    }

    public ConversionException(String message, Throwable cause) {
        super(message, cause);
    }
}
