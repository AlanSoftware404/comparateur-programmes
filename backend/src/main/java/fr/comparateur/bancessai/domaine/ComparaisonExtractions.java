package fr.comparateur.bancessai.domaine;

import java.util.List;
import java.util.Map;

import fr.comparateur.extraction.domaine.MesureVerifiee;

/**
 * Comparaison, pour un fichier d'un rapport, de ce que chaque modèle a extrait, passage par passage.
 *
 * @param nonLocalisees mesures dont la citation est introuvable dans le texte actuel (citation non vérifiée,
 *                      ou texte modifié depuis le banc d'essai), par modèle
 */
public record ComparaisonExtractions(String dossier, String fichier, int repetition, List<String> modeles,
                                     List<CouvertureModele> couvertures, List<Passage> passages,
                                     Map<String, List<MesureVerifiee>> nonLocalisees) {}
