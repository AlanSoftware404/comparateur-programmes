package fr.comparateur.extraction.service;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

import fr.comparateur.extraction.domaine.Emplacement;
import fr.comparateur.extraction.domaine.MesureVerifiee;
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
        return localiser(citation, texteSource).isPresent();
    }

    /** Refait les deux vérifications d'une mesure contre un texte (ex. à l'import d'une extraction déjà stockée). */
    public MesureVerifiee reverifier(MesureVerifiee mesure, String texteSource) {
        boolean citationVerifiee = estPresente(mesure.citation(), texteSource);
        return new MesureVerifiee(mesure.theme(), mesure.resume(), mesure.citation(), mesure.chiffrageAnnonce(),
                citationVerifiee, statutChiffrage(mesure.chiffrageAnnonce(), mesure.citation(), citationVerifiee));
    }

    /** Où se trouve la citation dans le texte source normalisé ; vide si elle n'y est pas (ou trop courte). */
    public Optional<Emplacement> localiser(String citation, String texteSource) {
        if (citation == null || texteSource == null) {
            return Optional.empty();
        }
        String c = nettoyerBords(normaliser(citation));
        if (c.length() < LONGUEUR_MIN) {
            return Optional.empty();
        }
        int debut = normaliser(texteSource).indexOf(c);
        return debut < 0 ? Optional.empty() : Optional.of(new Emplacement(debut, debut + c.length()));
    }

    /** Un chiffrage doit parler d'argent : euro, €, million, milliard (et leurs abréviations). */
    private static final Pattern SOMME_ARGENT = Pattern.compile("euro|€|\\bmd\\b|\\bmds\\b|\\bm€|million|milliard");

    /**
     * Un chiffrage n'est vérifié que s'il figure dans la citation de sa propre mesure, elle-même vérifiée
     * dans la source (empêche d'attribuer à une mesure le montant d'une autre), et s'il exprime une somme
     * d'argent (empêche de prendre un paramètre de la mesure, comme « 5 % », pour un coût).
     */
    public StatutChiffrage statutChiffrage(String chiffrage, String citation, boolean citationVerifiee) {
        if (chiffrage == null || chiffrage.isBlank()) {
            return StatutChiffrage.AUCUN;
        }
        String normalise = normaliser(chiffrage);
        boolean dansCitation = citation != null && normaliser(citation).contains(nettoyerBords(normalise));
        boolean sommeArgent = SOMME_ARGENT.matcher(normalise).find();
        return citationVerifiee && dansCitation && sommeArgent ? StatutChiffrage.VERIFIE : StatutChiffrage.NON_VERIFIE;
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
