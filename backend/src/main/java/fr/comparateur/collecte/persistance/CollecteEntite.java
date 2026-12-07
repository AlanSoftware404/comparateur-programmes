package fr.comparateur.collecte.persistance;

import java.time.OffsetDateTime;

import fr.comparateur.collecte.domaine.StatutCollecte;
import fr.comparateur.source.persistance.SourceEntite;
import fr.comparateur.source.persistance.VersionSourceEntite;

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

/** Une ligne du journal des collectes : quand une source a été vérifiée, avec quel résultat. */
@Entity
@Table(name = "collecte")
public class CollecteEntite {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "source_id")
    private SourceEntite source;

    @Column(name = "realisee_le", nullable = false)
    private OffsetDateTime realiseeLe;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutCollecte statut;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "version_source_id")
    private VersionSourceEntite versionSource;

    @Column(columnDefinition = "text")
    private String message;

    protected CollecteEntite() {
        // requis par JPA
    }

    public CollecteEntite(SourceEntite source, OffsetDateTime realiseeLe, StatutCollecte statut,
                          VersionSourceEntite versionSource, String message) {
        this.source = source;
        this.realiseeLe = realiseeLe;
        this.statut = statut;
        this.versionSource = versionSource;
        this.message = message;
    }

    public Long getId() { return id; }
    public StatutCollecte getStatut() { return statut; }
    public String getMessage() { return message; }
}
