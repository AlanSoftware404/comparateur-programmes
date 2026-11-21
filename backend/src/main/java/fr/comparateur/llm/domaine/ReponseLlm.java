package fr.comparateur.llm.domaine;

public record ReponseLlm<T>(T contenu, long tokensEntree, long tokensSortie) {}
