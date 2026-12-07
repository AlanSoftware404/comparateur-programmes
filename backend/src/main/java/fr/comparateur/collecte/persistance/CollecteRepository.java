package fr.comparateur.collecte.persistance;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CollecteRepository extends JpaRepository<CollecteEntite, Long> {

    List<CollecteEntite> findBySourceIdOrderByRealiseeLeDesc(Long sourceId);
}
