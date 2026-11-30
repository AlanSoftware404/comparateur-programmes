package fr.comparateur.source.persistance;

import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Le texte d'une source à un instant donné, identifié par son empreinte SHA-256. */
@Entity
@Table(name = "version_source")
public class VersionSourceEntite {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "source_id")
    private SourceEntite source;

    @Column(name = "recuperee_le", nullable = false)
    private OffsetDateTime recupereeLe;

    @Column(nullable = false, columnDefinition = "bpchar(64)")
    private String empreinte;

    @Column(nullable = false, columnDefinition = "text")
    private String texte;

    protected VersionSourceEntite() {
        // requis par JPA
    }

    public VersionSourceEntite(SourceEntite source, OffsetDateTime recupereeLe, String empreinte, String texte) {
        this.source = source;
        this.recupereeLe = recupereeLe;
        this.empreinte = empreinte;
        this.texte = texte;
    }

    public Long getId() { return id; }
    public SourceEntite getSource() { return source; }
    public OffsetDateTime getRecupereeLe() { return recupereeLe; }
    public String getEmpreinte() { return empreinte; }
    public String getTexte() { return texte; }
}
