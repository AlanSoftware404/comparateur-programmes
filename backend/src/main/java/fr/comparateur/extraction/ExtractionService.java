package fr.comparateur.extraction;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;

import fr.comparateur.llm.CalculateurCout;
import fr.comparateur.llm.ClientLlm;
import fr.comparateur.llm.LlmProperties;
import fr.comparateur.llm.ModeleLlm;
import fr.comparateur.llm.ReponseLlm;

/**
 * Extrait les mesures d'un texte de programme avec un modèle donné,
 * vérifie chaque citation contre la source et calcule les métriques.
 *
 * Même prompt pour tous les candidats et tous les modèles : c'est une condition de la neutralité.
 */
@Service
public class ExtractionService {

    /** ~150 000 tokens : au-delà, il faudra découper le texte. */
    static final int TAILLE_MAX_CARACTERES = 600_000;

    static final String INSTRUCTIONS = """
            Tu es un assistant d'extraction factuelle et strictement neutre.
            On te fournit le texte d'un programme politique. Extrais chaque mesure concrète qu'il propose.

            Règles :
            - citation : recopie EXACTEMENT, mot pour mot, un passage continu du texte (une à trois phrases)
              qui énonce la mesure. Ne reformule pas, ne corrige pas les fautes, n'ajoute pas de points de
              suspension, ne fusionne pas deux passages distincts.
            - resume : une seule phrase neutre et descriptive (ce que la mesure change, et pour qui).
              Aucun jugement de valeur, aucun adjectif évaluatif, pas de reprise des formules de campagne.
            - theme : le thème le plus adapté parmi la liste imposée.
            - chiffrageAnnonce : le coût, le montant ou le financement que le texte annonce pour cette mesure,
              recopié tel quel. Mets null si le texte n'en donne pas. N'estime jamais un montant toi-même.
            - N'invente rien. Ignore les constats, les slogans et les critiques des adversaires :
              seules les propositions comptent.
            """;

    private final ClientLlm clientLlm;
    private final VerificateurCitations verificateur;
    private final CalculateurCout calculateurCout;
    private final LlmProperties props;

    public ExtractionService(ClientLlm clientLlm, VerificateurCitations verificateur,
                             CalculateurCout calculateurCout, LlmProperties props) {
        this.clientLlm = clientLlm;
        this.verificateur = verificateur;
        this.calculateurCout = calculateurCout;
        this.props = props;
    }

    public Set<String> modelesDisponibles() {
        return props.modeles().keySet();
    }

    public ResultatExtraction extraire(String texte, String cleModele) {
        ModeleLlm modele = props.modeles().get(cleModele);
        if (modele == null) {
            throw new IllegalArgumentException("Modèle inconnu : " + cleModele + ". Disponibles : " + modelesDisponibles());
        }
        if (texte == null || texte.isBlank()) {
            throw new IllegalArgumentException("Le texte est vide.");
        }
        if (texte.length() > TAILLE_MAX_CARACTERES) {
            throw new IllegalArgumentException("Texte trop long (" + texte.length() + " caractères, max "
                    + TAILLE_MAX_CARACTERES + ").");
        }

        long debut = System.nanoTime();
        ReponseLlm<ExtractionLlm> reponse = clientLlm.appeler(modele, INSTRUCTIONS, texte, ExtractionLlm.class);
        long dureeMs = (System.nanoTime() - debut) / 1_000_000;

        List<Mesure> brutes = reponse.contenu() == null || reponse.contenu().mesures() == null
                ? List.of()
                : reponse.contenu().mesures();
        List<MesureVerifiee> mesures = brutes.stream()
                .map(m -> MesureVerifiee.de(m, verificateur.estPresente(m.citation(), texte)))
                .toList();

        int verifiees = (int) mesures.stream().filter(MesureVerifiee::citationVerifiee).count();
        double taux = mesures.isEmpty() ? 0 : (double) verifiees / mesures.size();
        BigDecimal cout = calculateurCout.coutUsd(modele, reponse.tokensEntree(), reponse.tokensSortie());

        Metriques metriques = new Metriques(mesures.size(), verifiees, taux,
                reponse.tokensEntree(), reponse.tokensSortie(), cout, dureeMs);
        return new ResultatExtraction(cleModele, mesures, metriques);
    }
}
