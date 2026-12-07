-- Collecteur : garder le document original (preuve) et tracer chaque passage de collecte.

-- Le fichier tel que téléchargé (PDF, HTML…) : si le site le modifie ou le supprime, on peut toujours montrer
-- ce qui a été lu à la date de collecte. NULL pour les versions importées à la main (banc d'essai).
ALTER TABLE version_source
    ADD COLUMN contenu_original BYTEA,
    ADD COLUMN type_contenu     VARCHAR(100),
    ADD COLUMN origine          VARCHAR(20) NOT NULL DEFAULT 'IMPORT'
        CHECK (origine IN ('IMPORT', 'TELECHARGEMENT', 'FICHIER_LOCAL'));

-- Journal des collectes : une ligne par source et par passage, même quand rien n'a changé
-- (permet de savoir quand un document a été vérifié pour la dernière fois, et pourquoi une collecte a échoué).
CREATE TABLE collecte (
    id                BIGSERIAL PRIMARY KEY,
    source_id         BIGINT      NOT NULL REFERENCES source (id),
    realisee_le       TIMESTAMPTZ NOT NULL,
    statut            VARCHAR(20) NOT NULL
        CHECK (statut IN ('NOUVELLE_VERSION', 'INCHANGEE', 'ERREUR')),
    version_source_id BIGINT REFERENCES version_source (id),
    message           TEXT
);

CREATE INDEX idx_collecte_source ON collecte (source_id, realisee_le DESC);
