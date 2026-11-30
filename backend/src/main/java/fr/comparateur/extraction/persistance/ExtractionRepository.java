package fr.comparateur.extraction.persistance;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ExtractionRepository extends JpaRepository<ExtractionEntite, Long> {

    /** Empêche de réimporter (ou de repayer) la même extraction : même texte, même modèle, même prompt. */
    boolean existsByVersionSourceIdAndModeleAndVersionPrompt(Long versionSourceId, String modele, String versionPrompt);
}
