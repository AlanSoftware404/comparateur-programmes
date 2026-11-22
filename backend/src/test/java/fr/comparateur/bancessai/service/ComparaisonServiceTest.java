package fr.comparateur.bancessai.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import fr.comparateur.bancessai.client.StockageBancEssai;
import fr.comparateur.bancessai.config.BancEssaiProperties;
import fr.comparateur.bancessai.domaine.ComparaisonExtractions;
import fr.comparateur.bancessai.domaine.ParametresBancEssai;
import fr.comparateur.bancessai.domaine.Passage;
import fr.comparateur.bancessai.domaine.RapportBancEssai;
import fr.comparateur.bancessai.domaine.RapportIntrouvableException;
import fr.comparateur.bancessai.service.ComparaisonService.Localisee;
import fr.comparateur.extraction.domaine.Emplacement;
import fr.comparateur.extraction.domaine.MesureVerifiee;
import fr.comparateur.extraction.domaine.StatutChiffrage;
import fr.comparateur.extraction.domaine.Theme;
import fr.comparateur.extraction.service.ExtractionService;
import fr.comparateur.extraction.service.VerificateurCitations;
import fr.comparateur.llm.service.CalculateurCout;
import fr.comparateur.support.DonneesDeTest;

import tools.jackson.databind.json.JsonMapper;

class ComparaisonServiceTest {

    @TempDir
    Path dossier;

    @Test
    void regroupeLesCitationsQuiSeChevauchentDansLOrdreDuTexte() {
        List<Passage> passages = ComparaisonService.regrouper(List.of(
                new Localisee(new Emplacement(100, 150), "b", mesure("passage 2 vu par b")),
                new Localisee(new Emplacement(0, 40), "a", mesure("passage 1 vu par a")),
                new Localisee(new Emplacement(120, 180), "a", mesure("passage 2 vu par a, plus long")),
                new Localisee(new Emplacement(30, 60), "b", mesure("passage 1 vu par b"))));

        assertThat(passages).hasSize(2);
        assertThat(passages.get(0).mesuresParModele()).containsOnlyKeys("a", "b");
        assertThat(passages.get(1).numero()).isEqualTo(2);
        assertThat(passages.get(1).extrait()).isEqualTo("passage 2 vu par a, plus long");
    }

    @Test
    void comparerRelitUnVraiRapportEtCalculeLaCouverture() throws IOException {
        Path programmes = Files.createDirectories(dossier.resolve("programmes"));
        Files.writeString(programmes.resolve("candidat-x.txt"), DonneesDeTest.TEXTE);
        var props = new BancEssaiProperties(programmes.toString(), dossier.resolve("rapports").toString(), 3);
        var stockage = new StockageBancEssai(props, JsonMapper.builder().build());
        var catalogue = DonneesDeTest.catalogue();
        var extraction = new ExtractionService(DonneesDeTest.LLM_SIMULE, catalogue, new VerificateurCitations(), new CalculateurCout());
        RapportBancEssai rapport = new BancEssaiService(extraction, catalogue, new CalculateurCout(), stockage, props)
                .lancer(new ParametresBancEssai(null, null, 1));
        String nomDossier = Path.of(rapport.dossierRapport()).getFileName().toString();
        var service = new ComparaisonService(stockage, new VerificateurCitations());

        assertThat(service.listerRapports()).singleElement()
                .satisfies(r -> assertThat(r.dossier()).isEqualTo(nomDossier));

        ComparaisonExtractions comparaison = service.comparer(nomDossier, "candidat-x.txt", null);
        // le LLM simulé renvoie une citation exacte (localisée) et une citation inventée (non localisée)
        assertThat(comparaison.passages()).hasSize(1);
        assertThat(comparaison.nonLocalisees().get("test")).hasSize(1);
        assertThat(comparaison.couvertures()).singleElement().satisfies(c -> {
            assertThat(c.passagesCouverts()).isEqualTo(1);
            assertThat(c.taux()).isEqualTo(1.0);
            assertThat(c.nbNonLocalisees()).isEqualTo(1);
        });
    }

    @Test
    void refuseUnNomDeDossierQuiNEstPasUnRapport() {
        var props = new BancEssaiProperties(dossier.toString(), dossier.toString(), 3);
        var service = new ComparaisonService(new StockageBancEssai(props, JsonMapper.builder().build()), new VerificateurCitations());

        assertThatThrownBy(() -> service.comparer("../secret", "x.txt", 1)).isInstanceOf(RapportIntrouvableException.class);
        assertThatThrownBy(() -> service.comparer("banc-essai_2026", "x.txt", 1)).isInstanceOf(RapportIntrouvableException.class);
    }

    private static MesureVerifiee mesure(String citation) {
        return new MesureVerifiee(Theme.AUTRE, "résumé", citation, null, true, StatutChiffrage.AUCUN);
    }
}
