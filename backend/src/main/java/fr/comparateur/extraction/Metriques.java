package fr.comparateur.extraction;

import java.math.BigDecimal;

/** Métriques d'un appel d'extraction, utilisées par le banc d'essai. */
public record Metriques(
        int nbMesures,
        int nbCitationsVerifiees,
        double tauxVerification,
        long tokensEntree,
        long tokensSortie,
        BigDecimal coutUsd,
        long dureeMs) {}
