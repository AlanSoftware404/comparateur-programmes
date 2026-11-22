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
import fr.comparateur.bancessai.domaine.BancEssaiInvalideException;
import fr.comparateur.bancessai.domaine.ParametresBancEssai;
import fr.comparateur.bancessai.domaine.RapportBancEssai;
import fr.comparateur.extraction.service.ExtractionService;
import fr.comparateur.extraction.service.VerificateurCitations;
import fr.comparateur.llm.service.CalculateurCout;
import fr.comparateur.support.DonneesDeTest;

import tools.jackson.databind.json.JsonMapper;

class BancEssaiServiceTest {

    @TempDir
    Path dossier;

    private BancEssaiService service() throws IOException {
        Path programmes = Files.createDirectories(dossier.resolve("programmes"));
        Files.writeString(programmes.resolve("candidat-x.txt"), DonneesDeTest.TEXTE);
        var props = new BancEssaiProperties(programmes.toString(), dossier.resolve("rapports").toString(), 3);
        var catalogue = DonneesDeTest.catalogue();
        var extraction = new ExtractionService(DonneesDeTest.LLM_SIMULE, catalogue,
                new VerificateurCitations(), new CalculateurCout());
        var stockage = new StockageBancEssai(props, JsonMapper.builder().build());
        return new BancEssaiService(extraction, catalogue, new CalculateurCout(), stockage, props);
    }

    @Test
    void laSimulationNAppelleAucunLlmEtDonneUnPlafond() throws IOException {
        var estimation = service().estimer(new ParametresBancEssai(null, null, 2));

        assertThat(estimation.fichiers()).containsExactly("candidat-x.txt");
        assertThat(estimation.nbAppels()).isEqualTo(2);
        assertThat(estimation.coutMaxEstimeUsd()).isPositive();
        assertThat(dossier.resolve("rapports")).doesNotExist();
    }

    @Test
    void lanceLesEssaisEtEcritLeRapport() throws IOException {
        RapportBancEssai rapport = service().lancer(new ParametresBancEssai(List.of("candidat-x.txt"), List.of("test"), 2));

        assertThat(rapport.essais()).hasSize(2);
        assertThat(rapport.syntheses()).singleElement().satisfies(s -> {
            assertThat(s.tauxVerificationMoyen()).isEqualTo(0.5);
            assertThat(s.nbMesuresMoyen()).isEqualTo(2.0);
            assertThat(s.ecartTypeNbMesures()).isZero();
            assertThat(s.nbErreurs()).isZero();
            assertThat(s.tauxChiffragesVerifies()).isNull(); // le LLM simulé ne renvoie aucun chiffrage
        });
        Path dossierRapport = Path.of(rapport.dossierRapport());
        assertThat(dossierRapport.resolve("rapport.md")).content().contains("| test | 50,0 % | aucun |");
        assertThat(dossierRapport.resolve("candidat-x_test_1.json")).exists();
    }

    @Test
    void refuseUnFichierInconnuEtTropDeRepetitions() throws IOException {
        BancEssaiService service = service();
        assertThatThrownBy(() -> service.estimer(new ParametresBancEssai(List.of("absent.txt"), null, 1)))
                .isInstanceOf(BancEssaiInvalideException.class);
        assertThatThrownBy(() -> service.estimer(new ParametresBancEssai(null, null, 4)))
                .isInstanceOf(BancEssaiInvalideException.class);
    }

    @Test
    void decrireErreurAjouteLaCauseRacine() {
        var erreur = new RuntimeException("Request failed",
                new IllegalStateException("enveloppe", new java.net.SocketTimeoutException("timeout")));
        assertThat(BancEssaiService.decrireErreur(erreur))
                .isEqualTo("RuntimeException : Request failed (cause : SocketTimeoutException : timeout)");
    }
}
