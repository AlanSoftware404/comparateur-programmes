package fr.comparateur.extraction.domaine;

import java.util.List;

/** Format de sortie structurée demandé au LLM. */
public record ExtractionLlm(List<Mesure> mesures) {}
