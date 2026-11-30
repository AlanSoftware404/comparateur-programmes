package fr.comparateur.collecte.api;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import fr.comparateur.collecte.domaine.ResultatImport;
import fr.comparateur.collecte.service.ImportBancEssaiService;

@RestController
@RequestMapping("/api/collecte")
public class CollecteController {

    private final ImportBancEssaiService importService;

    public CollecteController(ImportBancEssaiService importService) {
        this.importService = importService;
    }

    @PostMapping("/import-banc-essai")
    public ResultatImport importer(@RequestBody DemandeImport demande) {
        return importService.importer(demande.dossier(), demande.fichier(), demande.modele(),
                demande.repetition() == null ? 1 : demande.repetition(), demande.versionPrompt());
    }
}
