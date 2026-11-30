package fr.comparateur.candidat.persistance;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data génère l'implémentation à partir des noms de méthodes. */
public interface CandidatRepository extends JpaRepository<CandidatEntite, Long> {

    Optional<CandidatEntite> findBySlug(String slug);

    List<CandidatEntite> findAllByOrderByNomAsc();
}
