package fr.comparateur.collecte.domaine;

import java.util.List;

/**
 * @param texte          texte prêt pour l'extraction et la vérification des citations
 * @param lignesRetirees lignes supprimées par le nettoyage (sans doublons) : toute règle automatique
 *                       se contrôle sur ce qu'elle retire
 */
public record TexteNettoye(String texte, List<String> lignesRetirees) {}
