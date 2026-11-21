package fr.comparateur.extraction.domaine;

import java.math.BigDecimal;
import java.util.List;

/** Métriques d'un appel d'extraction, utilisées par le banc d'essai. */
public record Metriques(
        int nbMesures,
        int nbCitationsVerifiees,
        double tauxVerification,
        long tokensEntree,
        long tokensSortie,
        BigDecimal coutUsd,
        long dureeMs) {

    public static Metriques calculer(List<MesureVerifiee> mesures, long tokensEntree, long tokensSortie,
                                     BigDecimal coutUsd, long dureeMs) {
        int verifiees = (int) mesures.stream().filter(MesureVerifiee::citationVerifiee).count();
        double taux = mesures.isEmpty() ? 0 : (double) verifiees / mesures.size();
        return new Metriques(mesures.size(), verifiees, taux, tokensEntree, tokensSortie, coutUsd, dureeMs);
    }
}
