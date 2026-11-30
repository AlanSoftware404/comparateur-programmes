package fr.comparateur.extraction.persistance;

import fr.comparateur.extraction.domaine.MesureVerifiee;
import fr.comparateur.extraction.domaine.StatutChiffrage;
import fr.comparateur.extraction.domaine.Theme;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Une mesure extraite et vérifiée, telle que stockée. */
@Entity
@Table(name = "mesure")
public class MesureEntite {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "extraction_id")
    private ExtractionEntite extraction;

    @Column(nullable = false)
    private int ordre;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Theme theme;

    @Column(nullable = false, columnDefinition = "text")
    private String resume;

    @Column(nullable = false, columnDefinition = "text")
    private String citation;

    @Column(name = "chiffrage_annonce", columnDefinition = "text")
    private String chiffrageAnnonce;

    @Column(name = "citation_verifiee", nullable = false)
    private boolean citationVerifiee;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut_chiffrage", nullable = false)
    private StatutChiffrage statutChiffrage;

    protected MesureEntite() {
        // requis par JPA
    }

    public static MesureEntite de(MesureVerifiee m) {
        MesureEntite e = new MesureEntite();
        e.theme = m.theme();
        e.resume = m.resume();
        e.citation = m.citation();
        e.chiffrageAnnonce = m.chiffrageAnnonce();
        e.citationVerifiee = m.citationVerifiee();
        e.statutChiffrage = m.statutChiffrage() == null ? StatutChiffrage.AUCUN : m.statutChiffrage();
        return e;
    }

    void rattacher(ExtractionEntite extraction, int ordre) {
        this.extraction = extraction;
        this.ordre = ordre;
    }

    public MesureVerifiee versDomaine() {
        return new MesureVerifiee(theme, resume, citation, chiffrageAnnonce, citationVerifiee, statutChiffrage);
    }

    public Long getId() { return id; }
    public int getOrdre() { return ordre; }
}
