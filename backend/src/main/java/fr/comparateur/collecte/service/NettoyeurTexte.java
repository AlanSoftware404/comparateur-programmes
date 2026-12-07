package fr.comparateur.collecte.service;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

import fr.comparateur.collecte.domaine.TexteNettoye;

/**
 * Nettoie le texte converti, sans IA, pour que les citations du modèle puissent être retrouvées mot pour mot.
 *
 * Leçons de la conversion manuelle du premier programme réel (journal d'étude, 22/11/2026) :
 * mots coupés en fin de ligne, en-têtes et numéros de page au milieu des phrases font rejeter des citations
 * correctes ; et une règle trop large a failli supprimer un encadré de chiffrages. D'où :
 * - une ligne contenant une somme d'argent n'est jamais supprimée ;
 * - les lignes retirées sont rendues, pour pouvoir contrôler le nettoyage.
 */
@Component
public class NettoyeurTexte {

    /**
     * Une ligne de bordure présente sur au moins 3 pages est un en-tête ou un pied de page. Pas « la moitié
     * des pages » : un titre courant de section (« 1 - Répondre aux urgences ») ne revient que sur les pages
     * de sa section.
     */
    private static final int PAGES_MIN_POUR_REPETITION = 3;
    /** Nombre de lignes en haut et en bas de chaque page où l'on cherche en-têtes, pieds et numéros de page. */
    private static final int LIGNES_EN_BORDURE = 2;
    /** Un en-tête répété contient du texte (au moins 3 lettres) : une ligne de chiffres seule n'en est pas un. */
    private static final Pattern LETTRES = Pattern.compile("\\p{L}{3}");

    /** « Page 3 », « p. 3 », « 3/24 » : sans ambiguïté, retirés en bordure de page. */
    private static final Pattern NUMERO_DE_PAGE_EXPLICITE =
            Pattern.compile("(?i)^((page|p\\.)\\s*\\d{1,3}(\\s*(/|sur)\\s*\\d{1,3})?|\\d{1,3}\\s*(/|sur)\\s*\\d{1,3})$");
    /** Un nombre seul : retiré seulement s'il ressemble au numéro de la page (sinon c'est peut-être une cellule de tableau). */
    private static final Pattern NOMBRE_SEUL = Pattern.compile("^\\d{1,3}$");
    private static final int ECART_MAX_NUMEROTATION = 5;
    private static final Pattern SOMME_ARGENT =
            Pattern.compile("(?i)\\d.*(€|\\beuros?\\b|\\bmds?\\b|milliards?|millions?)|(€|\\beuros?\\b|\\bmds?\\b|milliards?|millions?).*\\d");
    /** Mot coupé en fin de ligne, y compris juste avant un saut de page (d'où les lignes vides possibles). */
    private static final Pattern MOT_COUPE = Pattern.compile("(\\p{L})-\\n+(\\p{Ll})");
    private static final Pattern ESPACES = Pattern.compile("[ \\t]+");
    private static final Pattern LIGNES_VIDES = Pattern.compile("\\n{3,}");

    public TexteNettoye nettoyer(String brut) {
        // NFKC : ligatures « ﬁ » → « fi », espaces insécables → espaces ordinaires ; trait d'union conditionnel retiré
        String normalise = Normalizer.normalize(brut, Normalizer.Form.NFKC).replace("\u00AD", "").replace("\r", "");

        List<List<String>> pages = new ArrayList<>();
        for (String page : normalise.split(String.valueOf(ConvertisseurDocument.SAUT_DE_PAGE), -1)) {
            List<String> lignes = new ArrayList<>();
            for (String ligne : page.split("\n", -1)) {
                String propre = ESPACES.matcher(ligne).replaceAll(" ").strip();
                if (!propre.isEmpty()) {
                    lignes.add(propre);
                }
            }
            pages.add(lignes);
        }

        Set<String> repetees = enTetesEtPiedsDePage(pages);
        Set<String> retirees = new LinkedHashSet<>();
        StringBuilder texte = new StringBuilder();
        for (int p = 0; p < pages.size(); p++) {
            List<String> page = pages.get(p);
            for (int i = 0; i < page.size(); i++) {
                String ligne = page.get(i);
                boolean extremite = i == 0 || i == page.size() - 1;
                if (enBordure(i, page.size()) && aRetirer(ligne, repetees, extremite, p + 1)) {
                    retirees.add(ligne);
                    continue;
                }
                texte.append(ligne).append('\n');
            }
            texte.append('\n');
        }

        String resultat = MOT_COUPE.matcher(texte).replaceAll("$1$2");
        resultat = LIGNES_VIDES.matcher(resultat).replaceAll("\n\n").strip() + "\n";
        return new TexteNettoye(resultat, List.copyOf(retirees));
    }

    /**
     * Seules les lignes en haut ou en bas de page sont candidates : au milieu d'une page, une ligne répétée
     * est du contenu (en-tête de tableau, montant seul dans une cellule…), pas un en-tête de document.
     */
    private static boolean enBordure(int position, int nbLignes) {
        return position < LIGNES_EN_BORDURE || position >= nbLignes - LIGNES_EN_BORDURE;
    }

    private static boolean aRetirer(String ligne, Set<String> repetees, boolean extremite, int numeroPage) {
        if (SOMME_ARGENT.matcher(ligne).find()) {
            return false; // protection : jamais de chiffrage supprimé
        }
        if (NUMERO_DE_PAGE_EXPLICITE.matcher(ligne).matches() || repetees.contains(cle(ligne))) {
            return true;
        }
        return extremite && NOMBRE_SEUL.matcher(ligne).matches()
                && Math.abs(Integer.parseInt(ligne) - numeroPage) <= ECART_MAX_NUMEROTATION;
    }

    /**
     * Lignes de bordure identiques (aux numéros près : « Page 3 », « Page 4 ») répétées d'une page à l'autre.
     * Seuil : 3 pages pour une ligne de bordure quelconque ; 2 pages pour la toute première ligne de la page,
     * place typique d'un titre courant de section qui ne couvre parfois que deux pages.
     */
    private static Set<String> enTetesEtPiedsDePage(List<List<String>> pages) {
        long pagesNonVides = pages.stream().filter(p -> !p.isEmpty()).count();
        if (pagesNonVides < PAGES_MIN_POUR_REPETITION) {
            return Set.of();
        }
        Map<String, Integer> enBordure = new HashMap<>();
        Map<String, Integer> enPremiereLigne = new HashMap<>();
        for (List<String> page : pages) {
            Set<String> clesDeLaPage = new HashSet<>();
            for (int i = 0; i < page.size(); i++) {
                if (enBordure(i, page.size()) && LETTRES.matcher(page.get(i)).find()) {
                    clesDeLaPage.add(cle(page.get(i)));
                }
            }
            clesDeLaPage.forEach(c -> enBordure.merge(c, 1, Integer::sum));
            if (!page.isEmpty() && LETTRES.matcher(page.getFirst()).find()) {
                enPremiereLigne.merge(cle(page.getFirst()), 1, Integer::sum);
            }
        }
        Set<String> repetees = new HashSet<>();
        enBordure.forEach((c, n) -> {
            if (n >= PAGES_MIN_POUR_REPETITION) {
                repetees.add(c);
            }
        });
        enPremiereLigne.forEach((c, n) -> {
            if (n >= 2) {
                repetees.add(c);
            }
        });
        return repetees;
    }

    private static String cle(String ligne) {
        return ligne.replaceAll("\\d+", "#");
    }
}
