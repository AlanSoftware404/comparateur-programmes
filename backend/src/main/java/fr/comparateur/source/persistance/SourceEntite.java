package fr.comparateur.source.persistance;

import fr.comparateur.candidat.persistance.CandidatEntite;
import fr.comparateur.source.domaine.TypeDocument;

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

/** Document officiel suivi pour un candidat (validé par un humain dans le registre des sources). */
@Entity
@Table(name = "source")
public class SourceEntite {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "candidat_id")
    private CandidatEntite candidat;

    @Column(nullable = false)
    private String titre;

    @Column(nullable = false)
    private String url;

    @Enumerated(EnumType.STRING)
    @Column(name = "type_document", nullable = false)
    private TypeDocument typeDocument;

    @Column(nullable = false)
    private boolean active = true;

    protected SourceEntite() {
        // requis par JPA
    }

    public SourceEntite(CandidatEntite candidat, String titre, String url, TypeDocument typeDocument) {
        this.candidat = candidat;
        this.titre = titre;
        this.url = url;
        this.typeDocument = typeDocument;
    }

    public Long getId() { return id; }
    public CandidatEntite getCandidat() { return candidat; }
    public String getTitre() { return titre; }
    public String getUrl() { return url; }
    public TypeDocument getTypeDocument() { return typeDocument; }
    public boolean isActive() { return active; }
}
