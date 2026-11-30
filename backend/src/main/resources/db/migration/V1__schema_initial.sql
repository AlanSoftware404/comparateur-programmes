-- Schéma initial. Chaque modification future = un nouveau fichier V2__..., jamais d'édition de celui-ci :
-- Flyway applique les migrations dans l'ordre et refuse un fichier déjà appliqué qui aurait changé.

-- pgvector : type "vector" pour stocker des embeddings et les comparer par similarité.
-- Activé dès maintenant, utilisé à l'étape RAG (colonne d'embedding ajoutée par une migration ultérieure).
CREATE EXTENSION IF NOT EXISTS vector;

-- Un candidat (ou une liste, tant que le candidat n'est pas désigné).
CREATE TABLE candidat (
    id       BIGSERIAL PRIMARY KEY,
    slug     VARCHAR(80)  NOT NULL UNIQUE,   -- identifiant stable utilisé dans les URL de l'API
    nom      VARCHAR(200) NOT NULL,
    parti    VARCHAR(200),
    cree_le  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- Un document officiel suivi pour un candidat (page web ou PDF), validé par un humain.
CREATE TABLE source (
    id             BIGSERIAL PRIMARY KEY,
    candidat_id    BIGINT        NOT NULL REFERENCES candidat (id),
    titre          VARCHAR(300)  NOT NULL,
    url            VARCHAR(1000) NOT NULL,
    type_document  VARCHAR(10)   NOT NULL CHECK (type_document IN ('PDF', 'HTML', 'TEXTE')),
    active         BOOLEAN       NOT NULL DEFAULT TRUE,
    cree_le        TIMESTAMPTZ   NOT NULL DEFAULT now(),
    UNIQUE (candidat_id, url)
);

-- Le texte d'une source à un instant donné. Un texte identique (même empreinte) n'est jamais stocké deux fois :
-- c'est ce qui permet de ne relancer l'extraction (payante) que lorsque le document change.
CREATE TABLE version_source (
    id             BIGSERIAL PRIMARY KEY,
    source_id      BIGINT      NOT NULL REFERENCES source (id),
    recuperee_le   TIMESTAMPTZ NOT NULL,
    empreinte      CHAR(64)    NOT NULL,   -- SHA-256 du texte, en hexadécimal
    texte          TEXT        NOT NULL,   -- référence pour vérifier les citations
    UNIQUE (source_id, empreinte)
);

-- Un passage d'extraction par un modèle sur une version : traçabilité du modèle et du prompt utilisés.
CREATE TABLE extraction (
    id                 BIGSERIAL PRIMARY KEY,
    version_source_id  BIGINT        NOT NULL REFERENCES version_source (id),
    modele             VARCHAR(50)   NOT NULL,
    version_prompt     VARCHAR(20)   NOT NULL,
    realisee_le        TIMESTAMPTZ   NOT NULL,
    tokens_entree      BIGINT,
    tokens_sortie      BIGINT,
    cout_usd           NUMERIC(12, 6),
    duree_ms           BIGINT
);

-- Une mesure extraite, avec le résultat des vérifications faites par le code.
CREATE TABLE mesure (
    id                 BIGSERIAL PRIMARY KEY,
    extraction_id      BIGINT      NOT NULL REFERENCES extraction (id) ON DELETE CASCADE,
    ordre              INT         NOT NULL,   -- ordre d'apparition dans la réponse du modèle
    theme              VARCHAR(40) NOT NULL,
    resume             TEXT        NOT NULL,
    citation           TEXT        NOT NULL,
    chiffrage_annonce  TEXT,
    citation_verifiee  BOOLEAN     NOT NULL,
    statut_chiffrage   VARCHAR(20) NOT NULL
);

CREATE INDEX idx_source_candidat ON source (candidat_id);
CREATE INDEX idx_version_source ON version_source (source_id);
CREATE INDEX idx_extraction_version ON extraction (version_source_id);
CREATE INDEX idx_mesure_extraction ON mesure (extraction_id);
