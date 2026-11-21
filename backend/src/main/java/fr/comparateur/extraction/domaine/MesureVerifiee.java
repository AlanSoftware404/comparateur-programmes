package fr.comparateur.extraction.domaine;

/** Mesure enrichie du résultat de la vérification de sa citation. */
public record MesureVerifiee(
        Theme theme,
        String resume,
        String citation,
        String chiffrageAnnonce,
        boolean citationVerifiee) {

    public static MesureVerifiee de(Mesure m, boolean verifiee) {
        return new MesureVerifiee(m.theme(), m.resume(), m.citation(), m.chiffrageAnnonce(), verifiee);
    }
}
