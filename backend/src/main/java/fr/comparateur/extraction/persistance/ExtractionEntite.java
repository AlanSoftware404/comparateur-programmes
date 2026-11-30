package fr.comparateur.extraction.persistance;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

import fr.comparateur.source.persistance.VersionSourceEntite;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

/** Un passage d'extraction : quel modèle, avec quel prompt, sur quelle version de quelle source, pour quel coût. */
@Entity
@Table(name = "extraction")
public class ExtractionEntite {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "version_source_id")
    private VersionSourceEntite versionSource;

    @Column(nullable = false)
    private String modele;

    @Column(name = "version_prompt", nullable = false)
    private String versionPrompt;

    @Column(name = "realisee_le", nullable = false)
    private OffsetDateTime realiseeLe;

    @Column(name = "tokens_entree")
    private Long tokensEntree;

    @Column(name = "tokens_sortie")
    private Long tokensSortie;

    @Column(name = "cout_usd")
    private BigDecimal coutUsd;

    @Column(name = "duree_ms")
    private Long dureeMs;

    @OneToMany(mappedBy = "extraction", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("ordre")
    private List<MesureEntite> mesures = new ArrayList<>();

    protected ExtractionEntite() {
        // requis par JPA
    }

    public ExtractionEntite(VersionSourceEntite versionSource, String modele, String versionPrompt,
                            OffsetDateTime realiseeLe, Long tokensEntree, Long tokensSortie,
                            BigDecimal coutUsd, Long dureeMs) {
        this.versionSource = versionSource;
        this.modele = modele;
        this.versionPrompt = versionPrompt;
        this.realiseeLe = realiseeLe;
        this.tokensEntree = tokensEntree;
        this.tokensSortie = tokensSortie;
        this.coutUsd = coutUsd;
        this.dureeMs = dureeMs;
    }

    /** Rattache la mesure à cette extraction ; sauvegardée en cascade avec elle. */
    public void ajouterMesure(MesureEntite mesure) {
        mesure.rattacher(this, mesures.size());
        mesures.add(mesure);
    }

    public Long getId() { return id; }
    public VersionSourceEntite getVersionSource() { return versionSource; }
    public String getModele() { return modele; }
    public String getVersionPrompt() { return versionPrompt; }
    public OffsetDateTime getRealiseeLe() { return realiseeLe; }
    public BigDecimal getCoutUsd() { return coutUsd; }
    public List<MesureEntite> getMesures() { return mesures; }
}
