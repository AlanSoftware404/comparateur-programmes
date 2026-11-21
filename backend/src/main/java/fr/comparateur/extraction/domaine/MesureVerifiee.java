package fr.comparateur.extraction.domaine;

/** Mesure enrichie du résultat des vérifications de sa citation et de son chiffrage. */
public record MesureVerifiee(
        Theme theme,
        String resume,
        String citation,
        String chiffrageAnnonce,
        boolean citationVerifiee,
        StatutChiffrage statutChiffrage) {

    public static MesureVerifiee de(Mesure m, boolean citationVerifiee, StatutChiffrage statutChiffrage) {
        return new MesureVerifiee(m.theme(), m.resume(), m.citation(), m.chiffrageAnnonce(),
                citationVerifiee, statutChiffrage);
    }
}
