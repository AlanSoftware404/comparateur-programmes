package fr.comparateur.source.persistance;

import java.time.OffsetDateTime;

import fr.comparateur.source.domaine.OrigineVersion;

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

    /** Le fichier tel que téléchargé (preuve de ce qui a été lu) ; null pour un import manuel. */
    @Column(name = "contenu_original")
    private byte[] contenuOriginal;

    @Column(name = "type_contenu")
    private String typeContenu;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrigineVersion origine = OrigineVersion.IMPORT;

    protected VersionSourceEntite() {
        // requis par JPA
    }

    public VersionSourceEntite(SourceEntite source, OffsetDateTime recupereeLe, String empreinte, String texte) {
        this.source = source;
        this.recupereeLe = recupereeLe;
        this.empreinte = empreinte;
        this.texte = texte;
    }

    public VersionSourceEntite(SourceEntite source, OffsetDateTime recupereeLe, String empreinte, String texte,
                               OrigineVersion origine, byte[] contenuOriginal, String typeContenu) {
        this(source, recupereeLe, empreinte, texte);
        this.origine = origine;
        this.contenuOriginal = contenuOriginal;
        this.typeContenu = typeContenu;
    }

    public Long getId() { return id; }
    public SourceEntite getSource() { return source; }
    public OffsetDateTime getRecupereeLe() { return recupereeLe; }
    public String getEmpreinte() { return empreinte; }
    public String getTexte() { return texte; }
    public OrigineVersion getOrigine() { return origine; }
    public byte[] getContenuOriginal() { return contenuOriginal; }
    public String getTypeContenu() { return typeContenu; }
}
