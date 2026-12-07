package fr.comparateur.collecte.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import fr.comparateur.bancessai.service.BancEssaiService;
import fr.comparateur.collecte.config.RegistreSources;
import fr.comparateur.collecte.config.RegistreSources.CandidatRegistre;
import fr.comparateur.collecte.config.RegistreSources.SourceRegistre;
import fr.comparateur.collecte.domaine.RegistreInvalideException;
import fr.comparateur.collecte.domaine.ResultatImport;
import fr.comparateur.collecte.service.EnregistrementSources.VersionEnregistree;
import fr.comparateur.extraction.domaine.ResultatExtraction;
import fr.comparateur.extraction.persistance.ExtractionEntite;
import fr.comparateur.source.domaine.OrigineVersion;
import fr.comparateur.source.persistance.SourceEntite;

/**
 * Importe en base une extraction déjà payée lors d'un banc d'essai, au lieu de la relancer.
 *
 * Le fichier doit figurer dans le registre des sources (candidat, URL officielle). Les vérifications des citations
 * et des chiffrages sont refaites contre le texte enregistré, pour que la base ne contienne que des données cohérentes.
 * Idempotent : réimporter la même extraction (même texte, modèle et prompt) ne crée rien.
 */
@Service
public class ImportBancEssaiService {

    private final RegistreSources registre;
    private final BancEssaiService bancEssai;
    private final EnregistrementSources enregistrement;

    public ImportBancEssaiService(RegistreSources registre, BancEssaiService bancEssai,
                                  EnregistrementSources enregistrement) {
        this.registre = registre;
        this.bancEssai = bancEssai;
        this.enregistrement = enregistrement;
    }

    @Transactional
    public ResultatImport importer(String dossier, String fichier, String modele, int repetition, String versionPromptDemandee) {
        CandidatRegistre entreeCandidat = candidatDuFichier(fichier);
        SourceRegistre entreeSource = entreeCandidat.sources().stream()
                .filter(s -> fichier.equals(s.fichierLocal())).findFirst().orElseThrow();
        EnregistrementSources.verifierEntree(entreeSource, fichier);

        ResultatExtraction resultat = bancEssai.lireExtraction(dossier, fichier, modele, repetition);
        String versionPrompt = resultat.versionPrompt() != null ? resultat.versionPrompt() : versionPromptDemandee;
        if (versionPrompt == null || versionPrompt.isBlank()) {
            throw new RegistreInvalideException("Ce rapport ne précise pas la version du prompt : indique-la (ex. \"v4\").");
        }

        SourceEntite source = enregistrement.enregistrerSource(entreeCandidat, entreeSource);
        VersionEnregistree version = enregistrement.enregistrerVersion(source, bancEssai.lireProgramme(fichier),
                OrigineVersion.IMPORT, null, null);

        if (enregistrement.extractionExiste(version.version(), modele, versionPrompt)) {
            return new ResultatImport(entreeCandidat.slug(), source.getTitre(), version.version().getId(),
                    null, 0, false, true);
        }
        ExtractionEntite extraction = enregistrement.enregistrerExtraction(version.version(), modele, versionPrompt, resultat);
        return new ResultatImport(entreeCandidat.slug(), source.getTitre(), version.version().getId(), extraction.getId(),
                extraction.getMesures().size(), version.nouvelle(), false);
    }

    private CandidatRegistre candidatDuFichier(String fichier) {
        return registre.candidats().stream()
                .filter(c -> c.sources().stream().anyMatch(s -> fichier.equals(s.fichierLocal())))
                .findFirst()
                .orElseThrow(() -> new RegistreInvalideException(
                        "Aucune source du registre (donnees/sources.yml) ne correspond au fichier " + fichier));
    }
}
