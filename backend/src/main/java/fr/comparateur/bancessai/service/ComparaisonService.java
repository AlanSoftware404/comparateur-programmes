package fr.comparateur.bancessai.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import fr.comparateur.bancessai.client.StockageBancEssai;
import fr.comparateur.bancessai.domaine.BancEssaiInvalideException;
import fr.comparateur.bancessai.domaine.ComparaisonExtractions;
import fr.comparateur.bancessai.domaine.CouvertureModele;
import fr.comparateur.bancessai.domaine.Essai;
import fr.comparateur.bancessai.domaine.Passage;
import fr.comparateur.bancessai.domaine.RapportBancEssai;
import fr.comparateur.bancessai.domaine.ResumeRapport;
import fr.comparateur.extraction.domaine.Emplacement;
import fr.comparateur.extraction.domaine.MesureVerifiee;
import fr.comparateur.extraction.domaine.ResultatExtraction;
import fr.comparateur.extraction.service.VerificateurCitations;

/**
 * Relit les rapports du banc d'essai et compare les modèles passage par passage.
 *
 * Méthode : chaque citation est localisée dans le texte source ; les citations qui se chevauchent
 * (tous modèles confondus) forment un passage. La couverture d'un modèle est la part de ces passages
 * qu'il a trouvés. Limite assumée : un passage manqué par tous les modèles reste invisible.
 */
@Service
public class ComparaisonService {

    private static final Logger log = LoggerFactory.getLogger(ComparaisonService.class);

    private final StockageBancEssai stockage;
    private final VerificateurCitations verificateur;

    public ComparaisonService(StockageBancEssai stockage, VerificateurCitations verificateur) {
        this.stockage = stockage;
        this.verificateur = verificateur;
    }

    /** Rapports lisibles, du plus récent au plus ancien ; ceux d'un format antérieur sont ignorés. */
    public List<ResumeRapport> listerRapports() {
        List<ResumeRapport> resumes = new ArrayList<>();
        for (String dossier : stockage.listerDossiersRapports()) {
            try {
                resumes.add(ResumeRapport.de(dossier, stockage.lireRapport(dossier)));
            } catch (RuntimeException e) {
                log.info("Rapport ignoré (format antérieur ou illisible) : {}", dossier);
            }
        }
        return resumes;
    }

    public ComparaisonExtractions comparer(String dossier, String fichier, Integer repetitionDemandee) {
        RapportBancEssai rapport = stockage.lireRapport(dossier);
        int repetition = repetitionDemandee == null ? 1 : repetitionDemandee;
        if (!rapport.estimation().fichiers().contains(fichier)) {
            throw new BancEssaiInvalideException("Le rapport " + dossier + " ne contient pas le fichier " + fichier);
        }
        if (repetition < 1 || repetition > rapport.estimation().repetitions()) {
            throw new BancEssaiInvalideException("Répétition entre 1 et " + rapport.estimation().repetitions() + ".");
        }
        String texte = stockage.lireProgramme(fichier);
        List<String> modeles = rapport.estimation().modeles();

        List<Localisee> localisees = new ArrayList<>();
        Map<String, List<MesureVerifiee>> nonLocalisees = new LinkedHashMap<>();
        Map<String, Essai> essais = new LinkedHashMap<>();
        for (String modele : modeles) {
            Essai essai = trouverEssai(rapport, fichier, modele, repetition);
            essais.put(modele, essai);
            if (essai == null || !essai.estReussi()) {
                continue;
            }
            ResultatExtraction extraction = stockage.lireExtraction(dossier,
                    StockageBancEssai.nomExtraction(fichier, modele, repetition));
            for (MesureVerifiee mesure : extraction.mesures()) {
                Optional<Emplacement> emplacement = verificateur.localiser(mesure.citation(), texte);
                if (emplacement.isPresent()) {
                    localisees.add(new Localisee(emplacement.get(), modele, mesure));
                } else {
                    nonLocalisees.computeIfAbsent(modele, m -> new ArrayList<>()).add(mesure);
                }
            }
        }

        List<Passage> passages = regrouper(localisees);
        List<CouvertureModele> couvertures = modeles.stream()
                .map(m -> couverture(m, essais.get(m), passages, nonLocalisees.getOrDefault(m, List.of()).size()))
                .toList();
        return new ComparaisonExtractions(dossier, fichier, repetition, modeles, couvertures, passages, nonLocalisees);
    }

    /** Fusionne les citations qui se chevauchent, dans l'ordre du texte. */
    static List<Passage> regrouper(List<Localisee> localisees) {
        List<Localisee> triees = localisees.stream()
                .sorted(Comparator.comparingInt((Localisee l) -> l.emplacement().debut())).toList();
        List<List<Localisee>> groupes = new ArrayList<>();
        int finGroupe = -1;
        for (Localisee l : triees) {
            if (groupes.isEmpty() || l.emplacement().debut() >= finGroupe) {
                groupes.add(new ArrayList<>());
            }
            groupes.getLast().add(l);
            finGroupe = Math.max(finGroupe, l.emplacement().fin());
        }
        List<Passage> passages = new ArrayList<>();
        for (List<Localisee> groupe : groupes) {
            Map<String, List<MesureVerifiee>> parModele = new LinkedHashMap<>();
            groupe.forEach(l -> parModele.computeIfAbsent(l.modele(), m -> new ArrayList<>()).add(l.mesure()));
            String extrait = groupe.stream().map(l -> l.mesure().citation())
                    .max(Comparator.comparingInt(String::length)).orElse("");
            passages.add(new Passage(passages.size() + 1, extrait, parModele));
        }
        return passages;
    }

    private static CouvertureModele couverture(String modele, Essai essai, List<Passage> passages, int nbNonLocalisees) {
        if (essai == null || !essai.estReussi()) {
            String erreur = essai == null ? "Aucun essai pour ce modèle" : essai.erreur();
            return new CouvertureModele(modele, 0, passages.size(), 0, 0, 0, BigDecimal.ZERO, 0, erreur);
        }
        int couverts = (int) passages.stream().filter(p -> p.mesuresParModele().containsKey(modele)).count();
        double taux = passages.isEmpty() ? 0 : (double) couverts / passages.size();
        return new CouvertureModele(modele, couverts, passages.size(), taux, essai.metriques().nbMesures(),
                nbNonLocalisees, essai.metriques().coutUsd(), essai.metriques().dureeMs(), null);
    }

    private static Essai trouverEssai(RapportBancEssai rapport, String fichier, String modele, int repetition) {
        return rapport.essais().stream()
                .filter(e -> e.fichier().equals(fichier) && e.modele().equals(modele) && e.repetition() == repetition)
                .findFirst().orElse(null);
    }

    record Localisee(Emplacement emplacement, String modele, MesureVerifiee mesure) {}
}
