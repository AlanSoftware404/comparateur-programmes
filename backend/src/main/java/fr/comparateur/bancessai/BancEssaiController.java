package fr.comparateur.bancessai;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Outil de développement. Appels synchrones : un banc complet peut prendre plusieurs minutes.
 * Toujours lancer d'abord avec "simulation": true pour voir le coût maximum.
 */
@RestController
@RequestMapping("/api/banc-essai")
public class BancEssaiController {

    private final BancEssaiService service;

    public BancEssaiController(BancEssaiService service) {
        this.service = service;
    }

    @GetMapping("/fichiers")
    public List<String> fichiers() {
        return service.fichiersDisponibles();
    }

    @PostMapping
    public Object lancer(@RequestBody BancEssai.Demande demande) {
        return demande.estSimulation() ? service.estimer(demande) : service.lancer(demande);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> demandeInvalide(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(Map.of("erreur", e.getMessage()));
    }
}
