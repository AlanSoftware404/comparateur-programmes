package fr.comparateur.candidat.service;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import fr.comparateur.candidat.domaine.Candidat;
import fr.comparateur.candidat.persistance.CandidatEntite;
import fr.comparateur.candidat.persistance.CandidatRepository;
import fr.comparateur.source.persistance.VersionSourceRepository;

/** Candidats lus en base ; programmePublie = au moins un document récupéré pour ce candidat. */
@Service
@Transactional(readOnly = true)
public class CandidatService {

    private final CandidatRepository candidats;
    private final VersionSourceRepository versions;

    public CandidatService(CandidatRepository candidats, VersionSourceRepository versions) {
        this.candidats = candidats;
        this.versions = versions;
    }

    public List<Candidat> findAll() {
        return candidats.findAllByOrderByNomAsc().stream().map(this::versDomaine).toList();
    }

    public Optional<Candidat> findById(String slug) {
        return candidats.findBySlug(slug).map(this::versDomaine);
    }

    private Candidat versDomaine(CandidatEntite e) {
        return new Candidat(e.getSlug(), e.getNom(), e.getParti(), versions.existsBySourceCandidatId(e.getId()));
    }
}
