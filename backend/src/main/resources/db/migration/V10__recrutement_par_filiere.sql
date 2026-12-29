CREATE TABLE entreprise_filiere (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    entreprise_id BIGINT UNSIGNED NOT NULL,
    filiere_id BIGINT UNSIGNED NOT NULL,
    statut VARCHAR(16) NOT NULL,
    origine VARCHAR(16) NOT NULL,
    decide_par BIGINT UNSIGNED NULL,
    motif VARCHAR(500) NULL,
    decide_le DATETIME(6) NULL,
    UNIQUE KEY uk_entreprise_filiere (entreprise_id, filiere_id),
    KEY ix_entreprise_filiere_dashboard (filiere_id, statut, entreprise_id),
    CONSTRAINT fk_ef_entreprise FOREIGN KEY (entreprise_id) REFERENCES entreprise(id),
    CONSTRAINT fk_ef_filiere FOREIGN KEY (filiere_id) REFERENCES filiere(id),
    CONSTRAINT fk_ef_decide_par FOREIGN KEY (decide_par) REFERENCES compte(id),
    CONSTRAINT chk_ef_statut CHECK (statut IN ('EN_ATTENTE','VALIDEE','REFUSEE')),
    CONSTRAINT chk_ef_origine CHECK (origine IN ('HERITEE','DEMANDEE'))
);

CREATE TABLE offre_publication_filiere (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    offre_id BIGINT UNSIGNED NOT NULL,
    filiere_id BIGINT UNSIGNED NOT NULL,
    revision INT NOT NULL,
    statut VARCHAR(16) NOT NULL,
    origine VARCHAR(16) NOT NULL,
    decide_par BIGINT UNSIGNED NULL,
    motif VARCHAR(500) NULL,
    decide_le DATETIME(6) NULL,
    UNIQUE KEY uk_offre_publication (offre_id, filiere_id, revision),
    KEY ix_offre_publication_catalogue (filiere_id, statut, offre_id, revision),
    CONSTRAINT fk_opf_offre FOREIGN KEY (offre_id) REFERENCES offre(id) ON DELETE CASCADE,
    CONSTRAINT fk_opf_filiere FOREIGN KEY (filiere_id) REFERENCES filiere(id),
    CONSTRAINT fk_opf_decide_par FOREIGN KEY (decide_par) REFERENCES compte(id),
    CONSTRAINT chk_opf_statut CHECK (statut IN ('EN_ATTENTE','VALIDEE','REFUSEE')),
    CONSTRAINT chk_opf_origine CHECK (origine IN ('HERITEE','DEMANDEE'))
);

-- Sous Q5 historique, une entreprise validée pouvait cibler toute filière active.
INSERT INTO entreprise_filiere(entreprise_id, filiere_id, statut, origine)
SELECT e.id,f.id,'VALIDEE','HERITEE' FROM entreprise e CROSS JOIN filiere f
WHERE e.statut_validation='VALIDEE' AND (f.actif OR EXISTS(
    SELECT 1 FROM offre o JOIN offre_filiere t ON t.offre_id=o.id WHERE o.entreprise_id=e.id AND t.filiere_id=f.id
));

INSERT INTO offre_publication_filiere(offre_id,filiere_id,revision,statut,origine,motif)
SELECT o.id,f.filiere_id,o.revision_soumission,
       CASE WHEN o.statut IN ('PUBLIEE','CLOTUREE') THEN 'VALIDEE' ELSE o.statut END,
       'HERITEE',o.motif_refus
FROM offre o JOIN offre_filiere f ON f.offre_id=o.id
WHERE o.statut <> 'BROUILLON';
