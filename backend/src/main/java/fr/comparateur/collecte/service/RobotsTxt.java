package fr.comparateur.collecte.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Lecture d'un robots.txt (RFC 9309) : le site dit quels chemins les robots peuvent visiter.
 *
 * Règles appliquées : on prend le groupe qui nomme notre robot, sinon le groupe « * ». Parmi les règles
 * Allow / Disallow de ce groupe, la plus longue qui correspond au chemin l'emporte ; à égalité, Allow gagne.
 * Les jokers « * » (n'importe quelle suite) et « $ » (fin du chemin) sont pris en charge.
 */
public final class RobotsTxt {

    private record Regle(boolean autorise, String motif, Pattern expression) {}

    private final List<Regle> regles;

    private RobotsTxt(List<Regle> regles) {
        this.regles = regles;
    }

    /** Aucun robots.txt : tout est autorisé. */
    public static RobotsTxt toutAutorise() {
        return new RobotsTxt(List.of());
    }

    public static RobotsTxt lire(String contenu, String jetonRobot) {
        List<Regle> pourNous = new ArrayList<>();
        List<Regle> pourTous = new ArrayList<>();
        boolean groupeNous = false;
        boolean groupeTous = false;
        boolean nousNommes = false;
        boolean dansAgents = false; // vrai tant qu'on lit une suite de lignes User-agent

        for (String brute : contenu.split("\\R")) {
            String ligne = brute.replaceFirst("#.*", "").trim();
            int deuxPoints = ligne.indexOf(':');
            if (deuxPoints < 0) {
                continue;
            }
            String cle = ligne.substring(0, deuxPoints).trim().toLowerCase(Locale.ROOT);
            String valeur = ligne.substring(deuxPoints + 1).trim();
            switch (cle) {
                case "user-agent" -> {
                    if (!dansAgents) { // une nouvelle ligne User-agent après des règles ouvre un nouveau groupe
                        groupeNous = false;
                        groupeTous = false;
                    }
                    dansAgents = true;
                    if (valeur.equals("*")) {
                        groupeTous = true;
                    } else if (valeur.toLowerCase(Locale.ROOT).contains(jetonRobot.toLowerCase(Locale.ROOT))) {
                        groupeNous = true;
                        nousNommes = true;
                    }
                }
                case "allow", "disallow" -> {
                    dansAgents = false;
                    if (valeur.isEmpty()) {
                        continue; // « Disallow: » vide = rien d'interdit
                    }
                    Regle regle = new Regle(cle.equals("allow"), valeur, enExpression(valeur));
                    if (groupeNous) {
                        pourNous.add(regle);
                    }
                    if (groupeTous) {
                        pourTous.add(regle);
                    }
                }
                default -> dansAgents = false; // Sitemap, Crawl-delay… : ignorés
            }
        }
        return new RobotsTxt(nousNommes ? pourNous : pourTous);
    }

    /** @param chemin chemin de l'URL, avec sa requête éventuelle (ex. /documents/programme.pdf) */
    public boolean autorise(String chemin) {
        String c = chemin == null || chemin.isEmpty() ? "/" : chemin;
        Regle gagnante = null;
        for (Regle regle : regles) {
            if (!regle.expression().matcher(c).lookingAt()) {
                continue;
            }
            if (gagnante == null || regle.motif().length() > gagnante.motif().length()
                    || (regle.motif().length() == gagnante.motif().length() && regle.autorise())) {
                gagnante = regle;
            }
        }
        return gagnante == null || gagnante.autorise();
    }

    private static Pattern enExpression(String motif) {
        boolean finAncree = motif.endsWith("$");
        String corps = finAncree ? motif.substring(0, motif.length() - 1) : motif;
        StringBuilder expression = new StringBuilder();
        for (String morceau : corps.split("\\*", -1)) {
            if (!expression.isEmpty()) {
                expression.append(".*");
            }
            expression.append(Pattern.quote(morceau));
        }
        return Pattern.compile(expression + (finAncree ? "$" : ""));
    }
}
