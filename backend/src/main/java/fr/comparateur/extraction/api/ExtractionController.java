package fr.comparateur.extraction.api;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import fr.comparateur.extraction.domaine.ResultatExtraction;
import fr.comparateur.extraction.service.ExtractionService;

@RestController
@RequestMapping("/api/extraction")
public class ExtractionController {

    private final ExtractionService service;

    public ExtractionController(ExtractionService service) {
        this.service = service;
    }

    @GetMapping("/modeles")
    public List<String> modeles() {
        return service.modelesDisponibles();
    }

    @PostMapping
    public ResultatExtraction extraire(@RequestBody DemandeExtraction demande) {
        return service.extraire(demande.texte(), demande.modele());
    }
}
