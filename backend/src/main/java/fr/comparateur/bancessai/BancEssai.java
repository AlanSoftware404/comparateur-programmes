package fr.comparateur.bancessai;

import java.math.BigDecimal;
import java.util.List;

import fr.comparateur.extraction.Metriques;

/** Types échangés par le banc d'essai. */
public final class BancEssai {

    private BancEssai() {}

    /**
     * @param fichiers    noms de fichiers .txt du dossier des programmes (vide = tous)
     * @param modeles     clés des modèles à comparer (vide = tous)
     * @param repetitions nombre d'extractions par fichier et par modèle
     * @param simulation  si vrai, n'appelle aucun LLM et renvoie seulement l'estimation du coût
     */
    public record Demande(List<String> fichiers, List<String> modeles, Integer repetitions, Boolean simulation) {

        public boolean estSimulation() {
            return Boolean.TRUE.equals(simulation);
        }
    }

    public record Estimation(List<String> fichiers, List<String> modeles, int repetitions, int nbAppels,
                             long tokensEntreeEstimes, BigDecimal coutMaxEstimeUsd, String hypothese) {}

    /** Un appel d'extraction ; metriques est null si l'appel a échoué. */
    public record Essai(String fichier, String modele, int repetition, Metriques metriques, String erreur) {}

    public record SyntheseModele(String modele, int nbEssais, int nbErreurs,
                                 double tauxVerificationMoyen, double nbMesuresMoyen, double ecartTypeNbMesures,
                                 BigDecimal coutTotalUsd, long dureeMoyenneMs) {}

    public record Rapport(String horodatage, Estimation estimation, List<SyntheseModele> syntheses,
                          List<Essai> essais, BigDecimal coutTotalUsd, String dossierRapport) {}
}
