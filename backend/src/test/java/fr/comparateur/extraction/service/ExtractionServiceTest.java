package fr.comparateur.extraction.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;

import fr.comparateur.extraction.domaine.ExtractionLlm;
import fr.comparateur.extraction.domaine.Mesure;
import fr.comparateur.extraction.domaine.MesureVerifiee;
import fr.comparateur.extraction.domaine.Metriques;
import fr.comparateur.extraction.domaine.ResultatExtraction;
import fr.comparateur.extraction.domaine.StatutChiffrage;
import fr.comparateur.extraction.domaine.TexteInvalideException;
import fr.comparateur.extraction.domaine.Theme;
import fr.comparateur.llm.client.ClientLlm;
import fr.comparateur.llm.domaine.ModeleInconnuException;
import fr.comparateur.llm.domaine.ModeleLlm;
import fr.comparateur.llm.domaine.ReponseLlm;
import fr.comparateur.llm.service.CalculateurCout;
import fr.comparateur.support.DonneesDeTest;

class ExtractionServiceTest {

    private final ExtractionService service = new ExtractionService(
            DonneesDeTest.LLM_SIMULE, DonneesDeTest.catalogue(), new VerificateurCitations(), new CalculateurCout());

    @Test
    void verifieChaqueCitationEtCalculeLesMetriques() {
        ResultatExtraction resultat = service.extraire(DonneesDeTest.TEXTE, "test");

        assertThat(resultat.mesures()).extracting(MesureVerifiee::citationVerifiee).containsExactly(true, false);
        Metriques m = resultat.metriques();
        assertThat(m.nbMesures()).isEqualTo(2);
        assertThat(m.nbCitationsVerifiees()).isEqualTo(1);
        assertThat(m.tauxVerification()).isEqualTo(0.5);
        // 1 000 × 2 $/M + 500 × 10 $/M = 0,002 + 0,005
        assertThat(m.coutUsd()).isEqualByComparingTo("0.007");
    }

    @Test
    void refuseUnModeleInconnu() {
        assertThatThrownBy(() -> service.extraire(DonneesDeTest.TEXTE, "gpt-99"))
                .isInstanceOf(ModeleInconnuException.class)
                .hasMessageContaining("Modèle inconnu");
    }

    @Test
    void refuseUnTexteVide() {
        assertThatThrownBy(() -> service.extraire("  ", "test")).isInstanceOf(TexteInvalideException.class);
    }

    @Test
    void signaleUnChiffrageAttribueALaMauvaiseMesure() {
        String texte = """
                Nous augmenterons le salaire minimum de 5 % dès la première année du mandat.
                Les heures supplémentaires seront exonérées d'impôt sur le revenu jusqu'à 5 000 euros par an, \
                pour un coût estimé à 1,2 milliard d'euros.""";
        String chiffrage = "pour un coût estimé à 1,2 milliard d'euros";
        ClientLlm llm = reponseFixe(new ExtractionLlm(List.of(
                new Mesure(Theme.EMPLOI_TRAVAIL, "Hausse du salaire minimum de 5 %.",
                        "Nous augmenterons le salaire minimum de 5 % dès la première année du mandat.", chiffrage),
                new Mesure(Theme.ECONOMIE_FISCALITE, "Exonération des heures supplémentaires.",
                        "Les heures supplémentaires seront exonérées d'impôt sur le revenu jusqu'à 5 000 euros par an, "
                                + "pour un coût estimé à 1,2 milliard d'euros.", chiffrage))));
        var extraction = new ExtractionService(llm, DonneesDeTest.catalogue(), new VerificateurCitations(), new CalculateurCout());

        ResultatExtraction resultat = extraction.extraire(texte, "test");

        assertThat(resultat.mesures()).extracting(MesureVerifiee::statutChiffrage)
                .containsExactly(StatutChiffrage.NON_VERIFIE, StatutChiffrage.VERIFIE);
        assertThat(resultat.metriques().nbChiffrages()).isEqualTo(2);
        assertThat(resultat.metriques().nbChiffragesVerifies()).isEqualTo(1);
    }

    @Test
    void unChiffrageEcritEnTexteNullEstTraiteCommeAbsent() {
        // Cas réel observé avec Haiku : la chaîne "null" au lieu d'un vrai null
        ClientLlm llm = reponseFixe(new ExtractionLlm(List.of(
                new Mesure(Theme.EDUCATION, "Plafonnement des classes de primaire.",
                        "Le nombre d'élèves par classe sera plafonné à 24 en primaire.", "null"),
                new Mesure(Theme.SANTE, "Création de maisons de santé.",
                        "Nous créerons 500 maisons de santé pluriprofessionnelles dans les territoires sous-dotés d'ici 2030.",
                        " Non précisé. "))));
        var extraction = new ExtractionService(llm, DonneesDeTest.catalogue(), new VerificateurCitations(), new CalculateurCout());

        ResultatExtraction resultat = extraction.extraire(DonneesDeTest.TEXTE, "test");

        assertThat(resultat.mesures()).allSatisfy(m -> {
            assertThat(m.chiffrageAnnonce()).isNull();
            assertThat(m.statutChiffrage()).isEqualTo(StatutChiffrage.AUCUN);
        });
        assertThat(resultat.metriques().nbChiffrages()).isZero();
    }

    @Test
    void sansModelePreciseUtiliseLeModeleParDefaut() {
        assertThat(service.extraire(DonneesDeTest.TEXTE, null).modele()).isEqualTo("test");
        assertThat(service.extraire(DonneesDeTest.TEXTE, " ").modele()).isEqualTo("test");
    }

    private static ClientLlm reponseFixe(ExtractionLlm extraction) {
        return new ClientLlm() {
            @Override
            @SuppressWarnings("unchecked")
            public <T> ReponseLlm<T> appeler(ModeleLlm modele, String instructions, String texte, Class<T> type) {
                return new ReponseLlm<>((T) extraction, 100, 100);
            }
        };
    }
}
