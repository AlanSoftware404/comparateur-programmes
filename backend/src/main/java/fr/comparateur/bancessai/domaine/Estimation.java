package fr.comparateur.bancessai.domaine;

import java.math.BigDecimal;
import java.util.List;

/** Ce que va lancer le banc d'essai et son coût maximum, calculé sans appeler aucun LLM. */
public record Estimation(List<String> fichiers, List<String> modeles, int repetitions, int nbAppels,
                         long tokensEntreeEstimes, BigDecimal coutMaxEstimeUsd, String hypothese) {}
