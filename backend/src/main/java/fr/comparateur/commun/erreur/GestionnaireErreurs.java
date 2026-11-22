package fr.comparateur.commun.erreur;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Point unique de traduction des exceptions métier en réponses HTTP. */
@RestControllerAdvice
public class GestionnaireErreurs {

    public record ReponseErreur(String erreur) {}

    @ExceptionHandler(RequeteInvalideException.class)
    public ResponseEntity<ReponseErreur> requeteInvalide(RequeteInvalideException e) {
        return ResponseEntity.badRequest().body(new ReponseErreur(e.getMessage()));
    }

    @ExceptionHandler(RessourceIntrouvableException.class)
    public ResponseEntity<ReponseErreur> ressourceIntrouvable(RessourceIntrouvableException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ReponseErreur(e.getMessage()));
    }
}
