package fr.comparateur.bancessai.service;

import java.util.Locale;

import fr.comparateur.bancessai.domaine.Essai;
import fr.comparateur.bancessai.domaine.RapportBancEssai;
import fr.comparateur.bancessai.domaine.SyntheseModele;

/** Rapport lisible du banc d'essai (à joindre au README du projet par exemple). */
final class RapportMarkdown {

    private RapportMarkdown() {}

    static String generer(RapportBancEssai r) {
        StringBuilder sb = new StringBuilder();
        sb.append("# Banc d'essai — extraction de mesures\n\n")
          .append("- Date : ").append(r.horodatage()).append('\n')
          .append("- Fichiers : ").append(String.join(", ", r.estimation().fichiers())).append('\n')
          .append("- Répétitions par fichier et par modèle : ").append(r.estimation().repetitions()).append('\n')
          .append("- Coût total : ").append(r.coutTotalUsd()).append(" $\n\n")
          .append("## Synthèse par modèle\n\n")
          .append("| Modèle | Citations vérifiées | Chiffrages vérifiés | Mesures (moy.) | Écart-type mesures | Coût total | Durée moy. | Erreurs |\n")
          .append("|---|---|---|---|---|---|---|---|\n");
        for (SyntheseModele s : r.syntheses()) {
            sb.append("| ").append(s.modele())
              .append(" | ").append(pourcentage(s.tauxVerificationMoyen()))
              .append(" | ").append(s.tauxChiffragesVerifies() == null ? "aucun"
                      : pourcentage(s.tauxChiffragesVerifies()) + " (" + s.nbChiffrages() + ")")
              .append(" | ").append(String.format(Locale.FRENCH, "%.1f", s.nbMesuresMoyen()))
              .append(" | ").append(String.format(Locale.FRENCH, "%.1f", s.ecartTypeNbMesures()))
              .append(" | ").append(s.coutTotalUsd()).append(" $")
              .append(" | ").append(s.dureeMoyenneMs() / 1000).append(" s")
              .append(" | ").append(s.nbErreurs()).append('/').append(s.nbEssais())
              .append(" |\n");
        }
        sb.append("\n## Détail des essais\n\n")
          .append("| Fichier | Modèle | Rép. | Mesures | Citations vérifiées | Chiffrages vérifiés | Tokens entrée | Tokens sortie | Coût | Durée | Erreur |\n")
          .append("|---|---|---|---|---|---|---|---|---|---|---|\n");
        for (Essai e : r.essais()) {
            var m = e.metriques();
            sb.append("| ").append(e.fichier()).append(" | ").append(e.modele()).append(" | ").append(e.repetition());
            if (m == null) {
                sb.append(" | – | – | – | – | – | – | – | ").append(e.erreur().replace("|", "/")).append(" |\n");
            } else {
                sb.append(" | ").append(m.nbMesures())
                  .append(" | ").append(m.nbCitationsVerifiees())
                  .append(" | ").append(m.nbChiffragesVerifies()).append('/').append(m.nbChiffrages())
                  .append(" | ").append(m.tokensEntree())
                  .append(" | ").append(m.tokensSortie())
                  .append(" | ").append(m.coutUsd()).append(" $")
                  .append(" | ").append(m.dureeMs() / 1000).append(" s | |\n");
            }
        }
        sb.append("\nUn chiffrage est vérifié s'il figure dans la citation vérifiée de sa propre mesure ; ")
          .append("sinon il peut avoir été attribué à la mauvaise mesure.\n")
          .append("Les extractions complètes (mesures, citations, statut des chiffrages) sont dans les fichiers JSON de ce dossier.\n");
        return sb.toString();
    }

    static String pourcentage(double d) {
        return String.format(Locale.FRENCH, "%.1f %%", d * 100);
    }
}
