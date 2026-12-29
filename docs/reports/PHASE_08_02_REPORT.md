# Phase 8.2 — Extensions métier

## Périmètre

Référence `17b4c25`. Les migrations et mutations de recette ciblent le serveur isolé sur le port 34382. Les migrations de la base principale nécessitent une autorisation distincte. Les 84 exigences d’origine conservent leur historique de qualification.

## EXT-01 — Administration locale

La migration V8 crée un journal de nominations et un verrou transactionnel pour les opérations concurrentes. Le CLI authentifie l’accès au moyen des identifiants MySQL de l’opérateur et vérifie le nom du schéma, le port et l’UUID du serveur. Le compte de coordination reste inactif avant affectation. Un remplacement conserve l’ancien rattachement et active l’entrant dans la même transaction. Le rôle reste `COORDINATEUR`.

Sur la copie du jeu principal `stageensa_ext82`, Flyway a appliqué V8 et les empreintes de huit tables métier sont restées identiques. La filière QA82 a été créée puis renommée. Deux comptes ont été nommés, le remplacement a réussi et une désactivation sans remplaçant a échoué. Deux désactivations concurrentes ont ensuite donné un succès et un refus, avec un coordinateur actif restant. Une session HTTP ouverte sur QA82 a reçu HTTP 401 après révocation. Le journal de recette comporte les actions et motifs attendus.

Preuves sous `private/phase82-20261229-130406/` dans `flyway-v8.log`, `before.tsv`, `after-v8.tsv`, `cli-ext01.log` et `ext01-session.log`.
