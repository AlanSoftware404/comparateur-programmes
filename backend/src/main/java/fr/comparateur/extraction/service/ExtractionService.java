package fr.comparateur.extraction.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Service;

import fr.comparateur.extraction.domaine.ExtractionLlm;
import fr.comparateur.extraction.domaine.Mesure;
import fr.comparateur.extraction.domaine.MesureVerifiee;
import fr.comparateur.extraction.domaine.Metriques;
import fr.comparateur.extraction.domaine.ResultatExtraction;
import fr.comparateur.extraction.domaine.TexteInvalideException;
import fr.comparateur.llm.client.ClientLlm;
import fr.comparateur.llm.domaine.ModeleLlm;
import fr.comparateur.llm.domaine.ReponseLlm;
import fr.comparateur.llm.service.CalculateurCout;
import fr.comparateur.llm.service.CatalogueModeles;

/**
 * Extrait les mesures d'un texte de programme avec un modèle donné,
 * vérifie chaque citation et chaque chiffrage contre la source et calcule les métriques.
 *
 * Même prompt pour tous les candidats et tous les modèles : c'est une condition de la neutralité.
 */
@Service
public class ExtractionService {

    /** ~150 000 tokens : au-delà, il faudra découper le texte. */
    static final int TAILLE_MAX_CARACTERES = 600_000;

    private final ClientLlm clientLlm;
    private final CatalogueModeles catalogue;
    private final VerificateurCitations verificateur;
    private final CalculateurCout calculateurCout;

    public ExtractionService(ClientLlm clientLlm, CatalogueModeles catalogue,
                             VerificateurCitations verificateur, CalculateurCout calculateurCout) {
        this.clientLlm = clientLlm;
        this.catalogue = catalogue;
        this.verificateur = verificateur;
        this.calculateurCout = calculateurCout;
    }

    public List<String> modelesDisponibles() {
        return catalogue.cles();
    }

    /** @param cleModele clé du modèle, ou null pour le modèle par défaut de l'environnement */
    public ResultatExtraction extraire(String texte, String cleModele) {
        String cle = catalogue.resoudre(cleModele);
        ModeleLlm modele = catalogue.trouver(cle);
        valider(texte);

        long debut = System.nanoTime();
        ReponseLlm<ExtractionLlm> reponse = clientLlm.appeler(
                modele, InstructionsExtraction.TEXTE, texte, ExtractionLlm.class);
        long dureeMs = (System.nanoTime() - debut) / 1_000_000;

        List<MesureVerifiee> mesures = mesuresBrutes(reponse).stream()
                .map(m -> verifier(m, texte))
                .toList();
        BigDecimal cout = calculateurCout.coutUsd(modele, reponse.tokensEntree(), reponse.tokensSortie());
        Metriques metriques = Metriques.calculer(mesures, reponse.tokensEntree(), reponse.tokensSortie(), cout, dureeMs);

        return new ResultatExtraction(cle, InstructionsExtraction.VERSION, mesures, metriques);
    }

    private MesureVerifiee verifier(Mesure brute, String texte) {
        Mesure mesure = brute.avecChiffrageNormalise();
        boolean citationVerifiee = verificateur.estPresente(mesure.citation(), texte);
        return MesureVerifiee.de(mesure, citationVerifiee,
                verificateur.statutChiffrage(mesure.chiffrageAnnonce(), mesure.citation(), citationVerifiee));
    }

    private static void valider(String texte) {
        if (texte == null || texte.isBlank()) {
            throw new TexteInvalideException("Le texte est vide.");
        }
        if (texte.length() > TAILLE_MAX_CARACTERES) {
            throw new TexteInvalideException("Texte trop long (" + texte.length() + " caractères, max "
                    + TAILLE_MAX_CARACTERES + ").");
        }
    }

    private static List<Mesure> mesuresBrutes(ReponseLlm<ExtractionLlm> reponse) {
        ExtractionLlm contenu = reponse.contenu();
        return contenu == null || contenu.mesures() == null ? List.of() : contenu.mesures();
    }
}
