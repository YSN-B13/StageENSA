-- Phase 6.1. Enrichissement sans réécriture des comptes et offres existants.
ALTER TABLE compte ADD COLUMN session_revision BIGINT NOT NULL DEFAULT 0;
ALTER TABLE offre
    ADD COLUMN duree_min_appliquee INT NULL,
    ADD COLUMN duree_max_appliquee INT NULL,
    ADD CONSTRAINT chk_offre_duree_appliquee CHECK (
        (duree_min_appliquee IS NULL AND duree_max_appliquee IS NULL)
        OR (duree_min_appliquee IS NOT NULL AND duree_max_appliquee IS NOT NULL
            AND duree_min_appliquee > 0 AND duree_mois BETWEEN duree_min_appliquee AND duree_max_appliquee)
    );

INSERT INTO parametre_config(cle,valeur_numerique,unite,description,updated_at) VALUES
('DUREE_STAGE_INITIATION_MIN',1,'mois','Stage d’initiation : durée minimale',UTC_TIMESTAMP(6)),
('DUREE_STAGE_INITIATION_MAX',2,'mois','Stage d’initiation : durée maximale',UTC_TIMESTAMP(6)),
('DUREE_STAGE_ETE_MIN',2,'mois','Stage d’été : durée minimale',UTC_TIMESTAMP(6)),
('DUREE_STAGE_ETE_MAX',3,'mois','Stage d’été : durée maximale',UTC_TIMESTAMP(6)),
('DUREE_PFE_MIN',4,'mois','PFE : durée minimale',UTC_TIMESTAMP(6)),
('DUREE_PFE_MAX',6,'mois','PFE : durée maximale',UTC_TIMESTAMP(6));
