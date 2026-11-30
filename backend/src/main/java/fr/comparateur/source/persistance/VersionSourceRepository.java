package fr.comparateur.source.persistance;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface VersionSourceRepository extends JpaRepository<VersionSourceEntite, Long> {

    Optional<VersionSourceEntite> findBySourceIdAndEmpreinte(Long sourceId, String empreinte);

    /** Vrai si au moins un texte a été récupéré pour l'une des sources du candidat. */
    boolean existsBySourceCandidatId(Long candidatId);
}
