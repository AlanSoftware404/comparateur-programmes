package fr.comparateur.bancessai.domaine;

import java.util.List;
import java.util.Map;

import fr.comparateur.extraction.domaine.MesureVerifiee;

/**
 * Un passage du programme sur lequel au moins un modèle a extrait une mesure.
 * Les citations qui se chevauchent dans le texte source forment un seul passage.
 *
 * @param extrait            la plus longue citation du groupe, pour situer le passage
 * @param mesuresParModele   mesures de chaque modèle sur ce passage (absent = passage manqué)
 */
public record Passage(int numero, String extrait, Map<String, List<MesureVerifiee>> mesuresParModele) {}
