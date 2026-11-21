package fr.comparateur.bancessai.domaine;

import java.util.List;

/**
 * Ce que l'on demande au banc d'essai. Listes vides ou nulles = tout ce qui est disponible.
 *
 * @param fichiers    noms de fichiers .txt du dossier des programmes
 * @param modeles     clés des modèles à comparer
 * @param repetitions nombre d'extractions par fichier et par modèle (null = 1)
 */
public record ParametresBancEssai(List<String> fichiers, List<String> modeles, Integer repetitions) {}
