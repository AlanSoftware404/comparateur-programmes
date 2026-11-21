package fr.comparateur.llm;

public record ReponseLlm<T>(T contenu, long tokensEntree, long tokensSortie) {}
