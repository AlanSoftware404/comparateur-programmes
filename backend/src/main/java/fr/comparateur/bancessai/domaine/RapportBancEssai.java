package fr.comparateur.bancessai.domaine;

import java.math.BigDecimal;
import java.util.List;

public record RapportBancEssai(String horodatage, Estimation estimation, List<SyntheseModele> syntheses,
                               List<Essai> essais, BigDecimal coutTotalUsd, String dossierRapport) {}
