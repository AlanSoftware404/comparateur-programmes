package fr.comparateur.bancessai;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("comparateur.banc-essai")
public record BancEssaiProperties(String dossierProgrammes, String dossierRapports, int repetitionsMax) {}
