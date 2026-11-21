package fr.comparateur.bancessai.api;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import fr.comparateur.bancessai.service.BancEssaiService;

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

    /** Renvoie une Estimation en simulation, sinon un RapportBancEssai. */
    @PostMapping
    public Object lancer(@RequestBody DemandeBancEssai demande) {
        return demande.estSimulation()
                ? service.estimer(demande.versParametres())
                : service.lancer(demande.versParametres());
    }
}
