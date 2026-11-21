package fr.comparateur.extraction.domaine;

import java.util.List;

public record ResultatExtraction(String modele, List<MesureVerifiee> mesures, Metriques metriques) {}
