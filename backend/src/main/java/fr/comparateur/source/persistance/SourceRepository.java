package fr.comparateur.source.persistance;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SourceRepository extends JpaRepository<SourceEntite, Long> {

    Optional<SourceEntite> findByCandidatIdAndUrl(Long candidatId, String url);
}
