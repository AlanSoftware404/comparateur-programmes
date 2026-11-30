package fr.comparateur.candidat.persistance;

import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Ligne de la table candidat. Les entités JPA restent dans la couche persistance : l'API expose des records. */
@Entity
@Table(name = "candidat")
public class CandidatEntite {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String slug;

    @Column(nullable = false)
    private String nom;

    private String parti;

    @Column(name = "cree_le", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime creeLe;

    protected CandidatEntite() {
        // requis par JPA
    }

    public CandidatEntite(String slug, String nom, String parti) {
        this.slug = slug;
        this.nom = nom;
        this.parti = parti;
    }

    public Long getId() { return id; }
    public String getSlug() { return slug; }
    public String getNom() { return nom; }
    public String getParti() { return parti; }

    public void renommer(String nom, String parti) {
        this.nom = nom;
        this.parti = parti;
    }
}
