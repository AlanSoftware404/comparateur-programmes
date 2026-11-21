package fr.comparateur.extraction;

import java.util.Map;
import java.util.Set;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/extraction")
public class ExtractionController {

    public record DemandeExtraction(String texte, String modele) {}

    private final ExtractionService service;

    public ExtractionController(ExtractionService service) {
        this.service = service;
    }

    @GetMapping("/modeles")
    public Set<String> modeles() {
        return service.modelesDisponibles();
    }

    @PostMapping
    public ResultatExtraction extraire(@RequestBody DemandeExtraction demande) {
        return service.extraire(demande.texte(), demande.modele());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> demandeInvalide(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(Map.of("erreur", e.getMessage()));
    }
}
