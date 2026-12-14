package fr.comparateur.collecte.domaine;

/** Une page découverte dans un sommaire : son adresse et le texte du lien (« Chapitre 1 : Planification écologique »). */
public record LienSommaire(String url, String titre) {}
