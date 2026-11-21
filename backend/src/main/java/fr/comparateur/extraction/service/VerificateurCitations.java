package fr.comparateur.extraction.service;

import java.text.Normalizer;
import java.util.Locale;

import org.springframework.stereotype.Component;

import fr.comparateur.extraction.domaine.StatutChiffrage;

/**
 * Garde-fou anti-hallucination : vérifie, sans IA, qu'une citation (et son chiffrage) renvoyée par le LLM
 * existe bien dans le texte source.
 *
 * La comparaison tolère uniquement les différences typographiques (apostrophes et
 * guillemets typographiques, tirets, espaces insécables, retours à la ligne, casse).
 * Un seul mot changé suffit à rejeter la citation.
 */
@Component
public class VerificateurCitations {

    /** En dessous de cette longueur, une citation est trop courte pour prouver quoi que ce soit. */
    static final int LONGUEUR_MIN = 20;

    public boolean estPresente(String citation, String texteSource) {
        if (citation == null || texteSource == null) {
            return false;
        }
        String c = nettoyerBords(normaliser(citation));
        if (c.length() < LONGUEUR_MIN) {
            return false;
        }
        return normaliser(texteSource).contains(c);
    }

    /**
     * Un chiffrage n'est vérifié que s'il figure dans la citation de sa propre mesure,
     * elle-même vérifiée dans la source. Empêche d'attribuer à une mesure le montant d'une autre.
     */
    public StatutChiffrage statutChiffrage(String chiffrage, String citation, boolean citationVerifiee) {
        if (chiffrage == null || chiffrage.isBlank()) {
            return StatutChiffrage.AUCUN;
        }
        boolean dansCitation = citation != null
                && normaliser(citation).contains(nettoyerBords(normaliser(chiffrage)));
        return citationVerifiee && dansCitation ? StatutChiffrage.VERIFIE : StatutChiffrage.NON_VERIFIE;
    }

    static String normaliser(String s) {
        String r = Normalizer.normalize(s, Normalizer.Form.NFKC);
        r = r.replaceAll("[‘’‛ʼ`´]", "'")
             .replaceAll("[“”„«»]", "\"")
             .replaceAll("[‐-―−]", "-")
             .replace('…', '.')
             .replaceAll("[\\s  ]+", " ");
        return r.toLowerCase(Locale.FRENCH).strip();
    }

    /** Retire les guillemets, points de suspension et espaces que le LLM ajoute parfois autour. */
    private static String nettoyerBords(String s) {
        return s.replaceAll("^[\"'.\\s]+", "").replaceAll("[\"'.\\s]+$", "");
    }
}
