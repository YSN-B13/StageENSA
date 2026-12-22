-- Phase 3. Lie le rattachement historique à l’étudiant et à l’année de la candidature.
SET @stageensa_migration = IF(
    EXISTS (SELECT 1 FROM information_schema.statistics
        WHERE table_schema = DATABASE() AND table_name = 'inscription_universitaire'
            AND index_name = 'uk_inscription_identite_annee'),
    'SELECT 1',
    'ALTER TABLE inscription_universitaire ADD UNIQUE KEY uk_inscription_identite_annee (id, etudiant_id, annee_universitaire_id)'
);
PREPARE stageensa_ddl FROM @stageensa_migration;
EXECUTE stageensa_ddl;
DEALLOCATE PREPARE stageensa_ddl;

SET @stageensa_migration = IF(
    EXISTS (SELECT 1 FROM information_schema.table_constraints
        WHERE constraint_schema = DATABASE() AND table_name = 'candidature'
            AND constraint_name = 'fk_candidature_inscription_historique'),
    'SELECT 1',
    'ALTER TABLE candidature ADD CONSTRAINT fk_candidature_inscription_historique FOREIGN KEY (inscription_id, etudiant_id, annee_universitaire_id) REFERENCES inscription_universitaire(id, etudiant_id, annee_universitaire_id)'
);
PREPARE stageensa_ddl FROM @stageensa_migration;
EXECUTE stageensa_ddl;
DEALLOCATE PREPARE stageensa_ddl;
