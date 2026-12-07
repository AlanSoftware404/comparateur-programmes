package fr.comparateur.collecte.domaine;

import java.math.BigDecimal;
import java.util.List;

import fr.comparateur.source.domaine.OrigineVersion;

/**
 * Bilan de la collecte d'une source.
 *
 * @param origine          d'où vient le texte (téléchargement, ou fichier local en plan B) ; null en cas d'erreur
 * @param empreinte        début de l'empreinte SHA-256 du texte (pour repérer à l'œil un changement)
 * @param lignesRetirees   lignes supprimées par le nettoyage, à contrôler
 * @param extractionId     extraction lancée ou déjà existante ; null si l'extraction n'a pas été demandée
 * @param coutUsd          coût de l'extraction lancée pendant cette collecte (0 si déjà faite)
 * @param message          explication en cas d'erreur ou de plan B
 */
public record ResultatCollecte(String candidat, String source, String url, StatutCollecte statut, OrigineVersion origine,
                               Long versionSourceId, String empreinte, int nbCaracteres, List<String> lignesRetirees,
                               Long extractionId, Integer nbMesures, Integer nbCitationsVerifiees, BigDecimal coutUsd,
                               String message) {

    public static ResultatCollecte erreur(String candidat, String source, String url, String message) {
        return new ResultatCollecte(candidat, source, url, StatutCollecte.ERREUR, null, null, null, 0, List.of(),
                null, null, null, null, message);
    }
}
