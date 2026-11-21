package fr.comparateur.bancessai.domaine;

import java.math.BigDecimal;
import java.util.List;

import fr.comparateur.extraction.domaine.Metriques;

/**
 * Agrégat des essais d'un modèle : qualité moyenne, stabilité entre répétitions, coût, durée.
 *
 * @param tauxChiffragesVerifies part des chiffrages vérifiés sur l'ensemble des essais,
 *                               null si le modèle n'a renvoyé aucun chiffrage
 */
public record SyntheseModele(String modele, int nbEssais, int nbErreurs,
                             double tauxVerificationMoyen, double nbMesuresMoyen, double ecartTypeNbMesures,
                             int nbChiffrages, Double tauxChiffragesVerifies,
                             BigDecimal coutTotalUsd, long dureeMoyenneMs) {

    /** Les essais en échec comptent dans nbErreurs mais pas dans les moyennes. */
    public static SyntheseModele calculer(String modele, List<Essai> essais) {
        List<Metriques> ok = essais.stream().filter(Essai::estReussi).map(Essai::metriques).toList();
        double taux = ok.stream().mapToDouble(Metriques::tauxVerification).average().orElse(0);
        double moyenne = ok.stream().mapToInt(Metriques::nbMesures).average().orElse(0);
        double variance = ok.stream().mapToDouble(m -> Math.pow(m.nbMesures() - moyenne, 2)).average().orElse(0);
        int chiffrages = ok.stream().mapToInt(Metriques::nbChiffrages).sum();
        int chiffragesVerifies = ok.stream().mapToInt(Metriques::nbChiffragesVerifies).sum();
        Double tauxChiffrages = chiffrages == 0 ? null : (double) chiffragesVerifies / chiffrages;
        BigDecimal cout = ok.stream().map(Metriques::coutUsd).reduce(BigDecimal.ZERO, BigDecimal::add);
        long duree = (long) ok.stream().mapToLong(Metriques::dureeMs).average().orElse(0);
        return new SyntheseModele(modele, essais.size(), essais.size() - ok.size(),
                taux, moyenne, Math.sqrt(variance), chiffrages, tauxChiffrages, cout, duree);
    }
}
