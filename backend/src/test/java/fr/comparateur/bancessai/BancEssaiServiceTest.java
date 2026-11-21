package fr.comparateur.bancessai;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import fr.comparateur.bancessai.BancEssai.Demande;
import fr.comparateur.bancessai.BancEssai.Rapport;
import fr.comparateur.extraction.ExtractionService;
import fr.comparateur.extraction.ExtractionServiceTest;
import fr.comparateur.extraction.VerificateurCitations;
import fr.comparateur.llm.CalculateurCout;
import tools.jackson.databind.json.JsonMapper;

class BancEssaiServiceTest {

    @TempDir
    Path dossier;

    private BancEssaiService service() throws IOException {
        Path programmes = Files.createDirectories(dossier.resolve("programmes"));
        Files.writeString(programmes.resolve("candidat-x.txt"), ExtractionServiceTest.TEXTE);
        var props = new BancEssaiProperties(programmes.toString(), dossier.resolve("rapports").toString(), 3);
        var extraction = new ExtractionService(ExtractionServiceTest.LLM_SIMULE, new VerificateurCitations(),
                new CalculateurCout(), ExtractionServiceTest.PROPS);
        return new BancEssaiService(extraction, new CalculateurCout(), ExtractionServiceTest.PROPS, props,
                JsonMapper.builder().build());
    }

    @Test
    void laSimulationNAppelleAucunLlmEtDonneUnPlafond() throws IOException {
        var estimation = service().estimer(new Demande(null, null, 2, true));

        assertThat(estimation.fichiers()).containsExactly("candidat-x.txt");
        assertThat(estimation.nbAppels()).isEqualTo(2);
        assertThat(estimation.coutMaxEstimeUsd()).isPositive();
        assertThat(dossier.resolve("rapports")).doesNotExist();
    }

    @Test
    void lanceLesEssaisEtEcritLeRapport() throws IOException {
        Rapport rapport = service().lancer(new Demande(List.of("candidat-x.txt"), List.of("test"), 2, false));

        assertThat(rapport.essais()).hasSize(2);
        assertThat(rapport.syntheses()).singleElement().satisfies(s -> {
            assertThat(s.tauxVerificationMoyen()).isEqualTo(0.5);
            assertThat(s.nbMesuresMoyen()).isEqualTo(2.0);
            assertThat(s.ecartTypeNbMesures()).isZero();
            assertThat(s.nbErreurs()).isZero();
        });
        Path dossierRapport = Path.of(rapport.dossierRapport());
        assertThat(dossierRapport.resolve("rapport.md")).content().contains("| test | 50,0 % |");
        assertThat(dossierRapport.resolve("candidat-x_test_1.json")).exists();
    }
}
