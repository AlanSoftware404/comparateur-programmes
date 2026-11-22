package fr.comparateur.bancessai.domaine;

import java.math.BigDecimal;
import java.util.List;

/** Ligne de la liste des rapports disponibles. */
public record ResumeRapport(String dossier, String horodatage, List<String> fichiers, List<String> modeles,
                            int repetitions, BigDecimal coutTotalUsd) {

    public static ResumeRapport de(String dossier, RapportBancEssai rapport) {
        Estimation e = rapport.estimation();
        return new ResumeRapport(dossier, rapport.horodatage(), e.fichiers(), e.modeles(), e.repetitions(),
                rapport.coutTotalUsd());
    }
}
