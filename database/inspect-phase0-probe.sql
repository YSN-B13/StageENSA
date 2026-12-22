-- Depuis un client MySQL autorisé, avec stageensa_dev sélectionnée.
SELECT DATABASE() AS schema_selectionne, VERSION() AS version_mysql;

SELECT TABLE_SCHEMA, TABLE_NAME
FROM INFORMATION_SCHEMA.TABLES
WHERE TABLE_SCHEMA = 'stageensa_dev' AND TABLE_NAME = 'phase0_health_probe';

-- Après autorisation explicite et vérification de la cible, la commande proposée est
-- DROP TABLE stageensa_dev.phase0_health_probe;
