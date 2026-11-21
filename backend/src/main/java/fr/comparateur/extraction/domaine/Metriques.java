package fr.comparateur.extraction.domaine;

import java.math.BigDecimal;
import java.util.List;

/** Métriques d'un appel d'extraction, utilisées par le banc d'essai. */
public record Metriques(
        int nbMesures,
        int nbCitationsVerifiees,
        double tauxVerification,
        int nbChiffrages,
        int nbChiffragesVerifies,
        long tokensEntree,
        long tokensSortie,
        BigDecimal coutUsd,
        long dureeMs) {

    public static Metriques calculer(List<MesureVerifiee> mesures, long tokensEntree, long tokensSortie,
                                     BigDecimal coutUsd, long dureeMs) {
        int verifiees = (int) mesures.stream().filter(MesureVerifiee::citationVerifiee).count();
        double taux = mesures.isEmpty() ? 0 : (double) verifiees / mesures.size();
        int chiffrages = (int) mesures.stream().filter(m -> m.statutChiffrage() != StatutChiffrage.AUCUN).count();
        int chiffragesVerifies = (int) mesures.stream()
                .filter(m -> m.statutChiffrage() == StatutChiffrage.VERIFIE).count();
        return new Metriques(mesures.size(), verifiees, taux, chiffrages, chiffragesVerifies,
                tokensEntree, tokensSortie, coutUsd, dureeMs);
    }
}
