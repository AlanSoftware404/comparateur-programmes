package fr.comparateur.extraction;

import java.util.List;

public record ResultatExtraction(String modele, List<MesureVerifiee> mesures, Metriques metriques) {}
