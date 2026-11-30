package fr.comparateur.persistance;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import fr.comparateur.candidat.persistance.CandidatEntite;
import fr.comparateur.candidat.persistance.CandidatRepository;
import fr.comparateur.extraction.domaine.MesureVerifiee;
import fr.comparateur.extraction.domaine.StatutChiffrage;
import fr.comparateur.extraction.domaine.Theme;
import fr.comparateur.extraction.persistance.ExtractionEntite;
import fr.comparateur.extraction.persistance.ExtractionRepository;
import fr.comparateur.extraction.persistance.MesureEntite;
import fr.comparateur.source.domaine.TypeDocument;
import fr.comparateur.source.persistance.SourceEntite;
import fr.comparateur.source.persistance.SourceRepository;
import fr.comparateur.source.persistance.VersionSourceEntite;
import fr.comparateur.source.persistance.VersionSourceRepository;
import fr.comparateur.support.BaseDeDonneesDeTest;

/**
 * Teste le schéma réel (migrations Flyway sur PostgreSQL) et le mapping des entités.
 * Chaque test est annulé à la fin (transaction) : la base reste propre.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(BaseDeDonneesDeTest.class)
class PersistanceTest {

    @Autowired CandidatRepository candidats;
    @Autowired SourceRepository sources;
    @Autowired VersionSourceRepository versions;
    @Autowired ExtractionRepository extractions;

    @Test
    void enregistreEtRelitUneExtractionCompleteAvecSesMesures() {
        VersionSourceEntite version = versionDeTest("candidat-test-1", "a".repeat(64));
        ExtractionEntite extraction = new ExtractionEntite(version, "gpt-sol", "v4", OffsetDateTime.now(),
                1000L, 500L, new BigDecimal("0.010000"), 1234L);
        extraction.ajouterMesure(MesureEntite.de(new MesureVerifiee(Theme.SANTE, "Résumé 1",
                "Citation 1", null, true, StatutChiffrage.AUCUN)));
        extraction.ajouterMesure(MesureEntite.de(new MesureVerifiee(Theme.RETRAITES, "Résumé 2",
                "Citation 2", "3 milliards d'euros", true, StatutChiffrage.VERIFIE)));
        extractions.saveAndFlush(extraction);

        ExtractionEntite relue = extractions.findById(extraction.getId()).orElseThrow();
        assertThat(relue.getMesures()).extracting(MesureEntite::getOrdre).containsExactly(0, 1);
        assertThat(relue.getMesures().get(1).versDomaine().statutChiffrage()).isEqualTo(StatutChiffrage.VERIFIE);
        assertThat(extractions.existsByVersionSourceIdAndModeleAndVersionPrompt(version.getId(), "gpt-sol", "v4")).isTrue();
        assertThat(extractions.existsByVersionSourceIdAndModeleAndVersionPrompt(version.getId(), "gpt-sol", "v5")).isFalse();
        assertThat(versions.existsBySourceCandidatId(version.getSource().getCandidat().getId())).isTrue();
    }

    @Test
    void refuseDeStockerDeuxFoisLeMemeTextePourUneSource() {
        VersionSourceEntite version = versionDeTest("candidat-test-2", "b".repeat(64));

        VersionSourceEntite doublon = new VersionSourceEntite(version.getSource(), OffsetDateTime.now(), "b".repeat(64), "Autre texte");
        assertThatThrownBy(() -> versions.saveAndFlush(doublon)).isInstanceOf(DataIntegrityViolationException.class);
    }

    private VersionSourceEntite versionDeTest(String slug, String empreinte) {
        CandidatEntite candidat = candidats.save(new CandidatEntite(slug, "Candidat test", "Parti fictif"));
        SourceEntite source = sources.save(new SourceEntite(candidat, "Programme", "https://exemple.org/" + slug, TypeDocument.PDF));
        return versions.saveAndFlush(new VersionSourceEntite(source, OffsetDateTime.now(), empreinte, "Texte du programme"));
    }
}
