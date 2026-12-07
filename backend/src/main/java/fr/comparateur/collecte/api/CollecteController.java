package fr.comparateur.collecte.api;

import java.util.List;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import fr.comparateur.collecte.domaine.ResultatCollecte;
import fr.comparateur.collecte.domaine.ResultatImport;
import fr.comparateur.collecte.service.CollecteService;
import fr.comparateur.collecte.service.ImportBancEssaiService;

@RestController
@RequestMapping("/api/collecte")
public class CollecteController {

    private final CollecteService collecteService;
    private final ImportBancEssaiService importService;

    public CollecteController(CollecteService collecteService, ImportBancEssaiService importService) {
        this.collecteService = collecteService;
        this.importService = importService;
    }

    /**
     * Collecte les sources du registre (toutes, ou celles d'un candidat).
     * {@code extraire=true} lance l'extraction payante avec le modèle par défaut sur les textes pas encore analysés.
     */
    @PostMapping
    public List<ResultatCollecte> collecter(@RequestParam(required = false) String candidat,
                                            @RequestParam(defaultValue = "false") boolean extraire) {
        return collecteService.collecter(candidat, extraire);
    }

    @PostMapping("/import-banc-essai")
    public ResultatImport importer(@RequestBody DemandeImport demande) {
        return importService.importer(demande.dossier(), demande.fichier(), demande.modele(),
                demande.repetition() == null ? 1 : demande.repetition(), demande.versionPrompt());
    }
}
