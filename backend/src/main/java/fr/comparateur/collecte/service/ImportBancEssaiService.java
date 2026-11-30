package fr.comparateur.collecte.service;

import java.time.OffsetDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import fr.comparateur.bancessai.service.BancEssaiService;
import fr.comparateur.candidat.persistance.CandidatEntite;
import fr.comparateur.candidat.persistance.CandidatRepository;
import fr.comparateur.collecte.config.RegistreSources;
import fr.comparateur.collecte.config.RegistreSources.CandidatRegistre;
import fr.comparateur.collecte.config.RegistreSources.SourceRegistre;
import fr.comparateur.collecte.domaine.RegistreInvalideException;
import fr.comparateur.collecte.domaine.ResultatImport;
import fr.comparateur.extraction.domaine.Metriques;
import fr.comparateur.extraction.domaine.ResultatExtraction;
import fr.comparateur.extraction.persistance.ExtractionEntite;
import fr.comparateur.extraction.persistance.ExtractionRepository;
import fr.comparateur.extraction.persistance.MesureEntite;
import fr.comparateur.extraction.service.VerificateurCitations;
import fr.comparateur.source.persistance.SourceEntite;
import fr.comparateur.source.persistance.SourceRepository;
import fr.comparateur.source.persistance.VersionSourceEntite;
import fr.comparateur.source.persistance.VersionSourceRepository;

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
    private final VerificateurCitations verificateur;
    private final CandidatRepository candidats;
    private final SourceRepository sources;
    private final VersionSourceRepository versions;
    private final ExtractionRepository extractions;

    public ImportBancEssaiService(RegistreSources registre, BancEssaiService bancEssai, VerificateurCitations verificateur,
                                  CandidatRepository candidats, SourceRepository sources,
                                  VersionSourceRepository versions, ExtractionRepository extractions) {
        this.registre = registre;
        this.bancEssai = bancEssai;
        this.verificateur = verificateur;
        this.candidats = candidats;
        this.sources = sources;
        this.versions = versions;
        this.extractions = extractions;
    }

    @Transactional
    public ResultatImport importer(String dossier, String fichier, String modele, int repetition, String versionPromptDemandee) {
        CandidatRegistre entreeCandidat = candidatDuFichier(fichier);
        SourceRegistre entreeSource = sourceDuFichier(entreeCandidat, fichier);
        ResultatExtraction resultat = bancEssai.lireExtraction(dossier, fichier, modele, repetition);
        String versionPrompt = resultat.versionPrompt() != null ? resultat.versionPrompt() : versionPromptDemandee;
        if (versionPrompt == null || versionPrompt.isBlank()) {
            throw new RegistreInvalideException("Ce rapport ne précise pas la version du prompt : indique-la (ex. \"v4\").");
        }

        CandidatEntite candidat = enregistrerCandidat(entreeCandidat);
        SourceEntite source = sources.findByCandidatIdAndUrl(candidat.getId(), entreeSource.url())
                .orElseGet(() -> sources.save(new SourceEntite(candidat, entreeSource.titre(), entreeSource.url(), entreeSource.type())));

        String texte = bancEssai.lireProgramme(fichier);
        String empreinte = Empreintes.sha256(texte);
        var existante = versions.findBySourceIdAndEmpreinte(source.getId(), empreinte);
        VersionSourceEntite version = existante
                .orElseGet(() -> versions.save(new VersionSourceEntite(source, OffsetDateTime.now(), empreinte, texte)));

        if (extractions.existsByVersionSourceIdAndModeleAndVersionPrompt(version.getId(), modele, versionPrompt)) {
            return new ResultatImport(candidat.getSlug(), source.getTitre(), version.getId(), null, 0, false, true);
        }

        Metriques m = resultat.metriques();
        ExtractionEntite extraction = new ExtractionEntite(version, modele, versionPrompt, OffsetDateTime.now(),
                m.tokensEntree(), m.tokensSortie(), m.coutUsd(), m.dureeMs());
        resultat.mesures().forEach(mesure -> extraction.ajouterMesure(MesureEntite.de(verificateur.reverifier(mesure, texte))));
        extractions.save(extraction);

        return new ResultatImport(candidat.getSlug(), source.getTitre(), version.getId(), extraction.getId(),
                extraction.getMesures().size(), existante.isEmpty(), false);
    }

    private CandidatEntite enregistrerCandidat(CandidatRegistre entree) {
        CandidatEntite candidat = candidats.findBySlug(entree.slug())
                .orElseGet(() -> new CandidatEntite(entree.slug(), entree.nom(), entree.parti()));
        candidat.renommer(entree.nom(), entree.parti()); // le registre fait foi
        return candidats.save(candidat);
    }

    private CandidatRegistre candidatDuFichier(String fichier) {
        return registre.candidats().stream()
                .filter(c -> c.sources().stream().anyMatch(s -> fichier.equals(s.fichierLocal())))
                .findFirst()
                .orElseThrow(() -> new RegistreInvalideException(
                        "Aucune source du registre (donnees/sources.yml) ne correspond au fichier " + fichier));
    }

    private static SourceRegistre sourceDuFichier(CandidatRegistre candidat, String fichier) {
        SourceRegistre source = candidat.sources().stream()
                .filter(s -> fichier.equals(s.fichierLocal())).findFirst().orElseThrow();
        if (source.url() == null || !source.url().matches("https?://.+")) {
            throw new RegistreInvalideException("URL officielle manquante ou invalide pour " + fichier
                    + " dans donnees/sources.yml : aucune mesure sans source vérifiable.");
        }
        if (source.type() == null || source.titre() == null || source.titre().isBlank()) {
            throw new RegistreInvalideException("Titre ou type manquant pour " + fichier + " dans donnees/sources.yml.");
        }
        return source;
    }
}
