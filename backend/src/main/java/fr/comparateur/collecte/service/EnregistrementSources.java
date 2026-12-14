package fr.comparateur.collecte.service;

import java.time.OffsetDateTime;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import fr.comparateur.candidat.persistance.CandidatEntite;
import fr.comparateur.candidat.persistance.CandidatRepository;
import fr.comparateur.collecte.config.RegistreSources.CandidatRegistre;
import fr.comparateur.collecte.config.RegistreSources.SourceRegistre;
import fr.comparateur.collecte.domaine.RegistreInvalideException;
import fr.comparateur.collecte.domaine.StatutCollecte;
import fr.comparateur.collecte.persistance.CollecteEntite;
import fr.comparateur.collecte.persistance.CollecteRepository;
import fr.comparateur.extraction.domaine.Metriques;
import fr.comparateur.extraction.domaine.ResultatExtraction;
import fr.comparateur.extraction.persistance.ExtractionEntite;
import fr.comparateur.extraction.persistance.ExtractionRepository;
import fr.comparateur.extraction.persistance.MesureEntite;
import fr.comparateur.extraction.service.VerificateurCitations;
import fr.comparateur.source.domaine.OrigineVersion;
import fr.comparateur.source.persistance.SourceEntite;
import fr.comparateur.source.persistance.SourceRepository;
import fr.comparateur.source.persistance.VersionSourceEntite;
import fr.comparateur.source.persistance.VersionSourceRepository;

/**
 * Écritures en base communes au collecteur et à l'import du banc d'essai.
 * Chaque méthode est une transaction courte : l'appel au LLM (long, payant) se fait entre deux, jamais pendant.
 */
@Service
public class EnregistrementSources {

    /** @param nouvelle vrai si ce texte n'avait jamais été enregistré pour cette source */
    public record VersionEnregistree(VersionSourceEntite version, boolean nouvelle) {}

    private final CandidatRepository candidats;
    private final SourceRepository sources;
    private final VersionSourceRepository versions;
    private final ExtractionRepository extractions;
    private final CollecteRepository collectes;
    private final VerificateurCitations verificateur;

    public EnregistrementSources(CandidatRepository candidats, SourceRepository sources, VersionSourceRepository versions,
                                 ExtractionRepository extractions, CollecteRepository collectes,
                                 VerificateurCitations verificateur) {
        this.candidats = candidats;
        this.sources = sources;
        this.versions = versions;
        this.extractions = extractions;
        this.collectes = collectes;
        this.verificateur = verificateur;
    }

    /** Une source n'entre dans le système qu'avec une URL officielle, un titre et un format. */
    public static void verifierEntree(SourceRegistre source, String libelle) {
        if (source.url() == null || !source.url().matches("https?://.+")) {
            throw new RegistreInvalideException("URL officielle manquante ou invalide pour " + libelle
                    + " dans donnees/sources.yml : aucune mesure sans source vérifiable.");
        }
        if (source.type() == null || source.titre() == null || source.titre().isBlank()) {
            throw new RegistreInvalideException("Titre ou type manquant pour " + libelle + " dans donnees/sources.yml.");
        }
    }

    /** Crée ou met à jour le candidat (le registre fait foi), puis retrouve ou crée la source par son URL. */
    @Transactional
    public SourceEntite enregistrerSource(CandidatRegistre entreeCandidat, SourceRegistre entreeSource) {
        return enregistrerSource(entreeCandidat, entreeSource, null);
    }

    /** @param parent le sommaire d'où la page a été découverte, ou null */
    @Transactional
    public SourceEntite enregistrerSource(CandidatRegistre entreeCandidat, SourceRegistre entreeSource, SourceEntite parent) {
        CandidatEntite candidat = candidats.findBySlug(entreeCandidat.slug())
                .orElseGet(() -> new CandidatEntite(entreeCandidat.slug(), entreeCandidat.nom(), entreeCandidat.parti()));
        candidat.renommer(entreeCandidat.nom(), entreeCandidat.parti());
        CandidatEntite enregistre = candidats.save(candidat);
        SourceEntite source = sources.findByCandidatIdAndUrl(enregistre.getId(), entreeSource.url())
                .orElseGet(() -> new SourceEntite(enregistre, entreeSource.titre(), entreeSource.url(),
                        entreeSource.type(), parent));
        source.renommer(entreeSource.titre());
        return sources.save(source);
    }

    /** Retrouve la version par son empreinte, ou l'enregistre si ce texte est nouveau. */
    @Transactional
    public VersionEnregistree enregistrerVersion(SourceEntite source, String texte, OrigineVersion origine,
                                                 byte[] contenuOriginal, String typeContenu) {
        String empreinte = Empreintes.sha256(texte);
        Optional<VersionSourceEntite> existante = versions.findBySourceIdAndEmpreinte(source.getId(), empreinte);
        if (existante.isPresent()) {
            return new VersionEnregistree(existante.get(), false);
        }
        return new VersionEnregistree(versions.save(new VersionSourceEntite(source, OffsetDateTime.now(), empreinte,
                texte, origine, contenuOriginal, typeContenu)), true);
    }

    @Transactional(readOnly = true)
    public boolean extractionExiste(VersionSourceEntite version, String modele, String versionPrompt) {
        return extractions.existsByVersionSourceIdAndModeleAndVersionPrompt(version.getId(), modele, versionPrompt);
    }

    /** Enregistre une extraction ; les vérifications sont refaites contre le texte de la version, par sécurité. */
    @Transactional
    public ExtractionEntite enregistrerExtraction(VersionSourceEntite version, String modele, String versionPrompt,
                                                  ResultatExtraction resultat) {
        Metriques m = resultat.metriques();
        ExtractionEntite extraction = new ExtractionEntite(version, modele, versionPrompt, OffsetDateTime.now(),
                m.tokensEntree(), m.tokensSortie(), m.coutUsd(), m.dureeMs());
        resultat.mesures().forEach(mesure ->
                extraction.ajouterMesure(MesureEntite.de(verificateur.reverifier(mesure, version.getTexte()))));
        return extractions.save(extraction);
    }

    @Transactional
    public void journaliser(SourceEntite source, StatutCollecte statut, VersionSourceEntite version, String message) {
        collectes.save(new CollecteEntite(source, OffsetDateTime.now(), statut, version, message));
    }
}
