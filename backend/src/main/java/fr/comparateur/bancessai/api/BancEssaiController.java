package fr.comparateur.bancessai.api;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import fr.comparateur.bancessai.domaine.ComparaisonExtractions;
import fr.comparateur.bancessai.domaine.ResumeRapport;
import fr.comparateur.bancessai.service.BancEssaiService;
import fr.comparateur.bancessai.service.ComparaisonService;

/**
 * Outil de développement. Appels synchrones : un banc complet peut prendre plusieurs minutes.
 * Toujours lancer d'abord avec "simulation": true pour voir le coût maximum.
 */
@RestController
@RequestMapping("/api/banc-essai")
public class BancEssaiController {

    private final BancEssaiService service;
    private final ComparaisonService comparaison;

    public BancEssaiController(BancEssaiService service, ComparaisonService comparaison) {
        this.service = service;
        this.comparaison = comparaison;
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

    @GetMapping("/rapports")
    public List<ResumeRapport> rapports() {
        return comparaison.listerRapports();
    }

    /** Mesures de chaque modèle regroupées par passage du programme, avec la couverture de chacun. */
    @GetMapping("/rapports/{dossier}/comparaison")
    public ComparaisonExtractions comparer(@PathVariable String dossier, @RequestParam String fichier,
                                           @RequestParam(required = false) Integer repetition) {
        return comparaison.comparer(dossier, fichier, repetition);
    }
}
