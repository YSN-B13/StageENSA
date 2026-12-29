ALTER TABLE etudiant
    ADD COLUMN statut_validation VARCHAR(16) NOT NULL DEFAULT 'VALIDE',
    ADD COLUMN motif_validation VARCHAR(500) NULL,
    ADD COLUMN cycle_validation INT NOT NULL DEFAULT 1,
    ADD CONSTRAINT chk_etudiant_validation CHECK (
        statut_validation IN ('EN_ATTENTE','VALIDE','REFUSE')
        AND ((statut_validation = 'REFUSE' AND motif_validation IS NOT NULL)
             OR (statut_validation <> 'REFUSE' AND motif_validation IS NULL))
    );
