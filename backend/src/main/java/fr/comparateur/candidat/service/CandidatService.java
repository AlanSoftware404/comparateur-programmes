package fr.comparateur.candidat.service;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import fr.comparateur.candidat.domaine.Candidat;

/**
 * Source des candidats. Données fictives volontairement neutres,
 * à remplacer par une base (PostgreSQL) alimentée par le pipeline d'ingestion.
 */
@Service
public class CandidatService {

    private final List<Candidat> candidats = List.of(
            new Candidat("candidat-a", "Candidat A", "Parti fictif 1", true),
            new Candidat("candidat-b", "Candidat B", "Parti fictif 2", false),
            new Candidat("candidat-c", "Candidat C", "Parti fictif 3", true)
    );

    public List<Candidat> findAll() {
        return candidats;
    }

    public Optional<Candidat> findById(String id) {
        return candidats.stream().filter(c -> c.id().equals(id)).findFirst();
    }
}
