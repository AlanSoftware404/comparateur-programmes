package fr.comparateur.collecte.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import fr.comparateur.bancessai.client.StockageBancEssai;
import fr.comparateur.bancessai.config.BancEssaiProperties;
import fr.comparateur.bancessai.domaine.ParametresBancEssai;
import fr.comparateur.bancessai.service.BancEssaiService;
import fr.comparateur.candidat.persistance.CandidatRepository;
import fr.comparateur.collecte.config.RegistreSources;
import fr.comparateur.collecte.config.RegistreSources.CandidatRegistre;
import fr.comparateur.collecte.config.RegistreSources.SourceRegistre;
import fr.comparateur.collecte.domaine.RegistreInvalideException;
import fr.comparateur.collecte.domaine.ResultatImport;
import fr.comparateur.collecte.persistance.CollecteRepository;
import fr.comparateur.extraction.persistance.ExtractionRepository;
import fr.comparateur.extraction.persistance.MesureEntite;
import fr.comparateur.extraction.service.ExtractionService;
import fr.comparateur.extraction.service.VerificateurCitations;
import fr.comparateur.llm.service.CalculateurCout;
import fr.comparateur.source.domaine.TypeDocument;
import fr.comparateur.source.persistance.SourceRepository;
import fr.comparateur.source.persistance.VersionSourceRepository;
import fr.comparateur.support.BaseDeDonneesDeTest;
import fr.comparateur.support.DonneesDeTest;

import tools.jackson.databind.json.JsonMapper;

/** Parcours complet : banc d'essai (LLM simulé) → import en base → réimport sans doublon. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(BaseDeDonneesDeTest.class)
class ImportBancEssaiServiceTest {

    @TempDir
    Path dossier;

    @Autowired CandidatRepository candidats;
    @Autowired SourceRepository sources;
    @Autowired VersionSourceRepository versions;
    @Autowired ExtractionRepository extractions;
    @Autowired CollecteRepository collectes;

    @Test
    void importeUneExtractionPuisNeCreeRienAuDeuxiemeImport() throws IOException {
        var contexte = preparer("https://exemple.org/programme-fictif.pdf");

        ResultatImport premier = contexte.service().importer(contexte.dossierRapport(), "candidat-fictif.txt", "test", 1, null);
        assertThat(premier.dejaImporte()).isFalse();
        assertThat(premier.nouvelleVersion()).isTrue();
        assertThat(premier.nbMesures()).isEqualTo(2);
        // les vérifications sont refaites contre le texte : la citation inventée du LLM simulé reste rejetée
        assertThat(extractions.findById(premier.extractionId()).orElseThrow().getMesures())
                .extracting(m -> m.versDomaine().citationVerifiee()).containsExactly(true, false);
        assertThat(extractions.findById(premier.extractionId()).orElseThrow().getVersionPrompt()).isEqualTo("v4");

        ResultatImport second = contexte.service().importer(contexte.dossierRapport(), "candidat-fictif.txt", "test", 1, null);
        assertThat(second.dejaImporte()).isTrue();
        assertThat(second.versionSourceId()).isEqualTo(premier.versionSourceId());
        assertThat(candidats.findBySlug("candidat-fictif")).isPresent();
    }

    @Test
    void refuseUneSourceSansUrlOfficielle() throws IOException {
        var contexte = preparer("A_COMPLETER");

        assertThatThrownBy(() -> contexte.service().importer(contexte.dossierRapport(), "candidat-fictif.txt", "test", 1, null))
                .isInstanceOf(RegistreInvalideException.class)
                .hasMessageContaining("URL officielle");
    }

    private record Contexte(ImportBancEssaiService service, String dossierRapport) {}

    private Contexte preparer(String url) throws IOException {
        Path programmes = Files.createDirectories(dossier.resolve("programmes"));
        Files.writeString(programmes.resolve("candidat-fictif.txt"), DonneesDeTest.TEXTE);
        var props = new BancEssaiProperties(programmes.toString(), dossier.resolve("rapports").toString(), 3);
        var stockage = new StockageBancEssai(props, JsonMapper.builder().build());
        var catalogue = DonneesDeTest.catalogue();
        var extraction = new ExtractionService(DonneesDeTest.LLM_SIMULE, catalogue, new VerificateurCitations(), new CalculateurCout());
        var bancEssai = new BancEssaiService(extraction, catalogue, new CalculateurCout(), stockage, props);
        String dossierRapport = Path.of(bancEssai.lancer(new ParametresBancEssai(null, null, 1)).dossierRapport())
                .getFileName().toString();

        var registre = new RegistreSources(List.of(new CandidatRegistre("candidat-fictif", "Candidat A", "Parti fictif 1",
                List.of(new SourceRegistre("Programme fictif", url, TypeDocument.PDF, "candidat-fictif.txt", false)))));
        var enregistrement = new EnregistrementSources(candidats, sources, versions, extractions, collectes,
                new VerificateurCitations());
        var service = new ImportBancEssaiService(registre, bancEssai, enregistrement);
        return new Contexte(service, dossierRapport);
    }
}
