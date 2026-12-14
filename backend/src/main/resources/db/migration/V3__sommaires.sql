-- Sources découvertes à partir d'un sommaire (programme publié en ligne, un chapitre par page).
-- La page de sommaire est inscrite dans le registre ; chaque page de chapitre devient une source à part entière,
-- avec sa propre URL (lien direct depuis chaque mesure), son empreinte et ses extractions.
ALTER TABLE source ADD COLUMN parent_id BIGINT REFERENCES source (id);

CREATE INDEX idx_source_parent ON source (parent_id);
