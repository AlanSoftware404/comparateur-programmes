package fr.comparateur.extraction.domaine;

import java.util.List;

/**
 * @param versionPrompt version des instructions utilisées (null dans les rapports antérieurs au 30/11/2026)
 */
public record ResultatExtraction(String modele, String versionPrompt, List<MesureVerifiee> mesures, Metriques metriques) {}
