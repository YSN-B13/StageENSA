-- Script d'initialisation de la base de développement StageENSA (Phase 0)
-- À exécuter par un administrateur MySQL autorisé.
-- Remplacer <MOT_DE_PASSE_DEV> avant exécution ; ne jamais commiter de mot de passe réel.

CREATE DATABASE IF NOT EXISTS stageensa_dev
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

-- Exemple de création d'utilisateur dédié au développement local :
-- CREATE USER IF NOT EXISTS 'stageensa_dev'@'localhost' IDENTIFIED BY '<MOT_DE_PASSE_DEV>';
-- GRANT ALL PRIVILEGES ON stageensa_dev.* TO 'stageensa_dev'@'localhost';
-- FLUSH PRIVILEGES;
