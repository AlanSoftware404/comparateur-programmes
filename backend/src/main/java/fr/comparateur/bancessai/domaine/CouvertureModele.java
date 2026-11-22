package fr.comparateur.bancessai.domaine;

import java.math.BigDecimal;

/**
 * Exhaustivité d'un modèle sur un fichier : part des passages (trouvés par au moins un modèle)
 * que ce modèle a couverts. Le nombre de mesures seul mesure la granularité, pas l'exhaustivité.
 *
 * @param erreur message d'échec si l'extraction n'a pas abouti (les autres champs sont alors à zéro)
 */
public record CouvertureModele(String modele, int passagesCouverts, int totalPassages, double taux,
                               int nbMesures, int nbNonLocalisees, BigDecimal coutUsd, long dureeMs,
                               String erreur) {}
