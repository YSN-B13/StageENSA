# Phase 8.2 — Extensions métier

## Périmètre

Référence `17b4c25`. Les migrations et mutations de recette ciblent le serveur isolé sur le port 34382. Les migrations de la base principale nécessitent une autorisation distincte. Les 84 exigences d’origine conservent leur historique de qualification.

## EXT-01 — Administration locale

La migration V8 crée un journal de nominations et un verrou transactionnel pour les opérations concurrentes. Le CLI authentifie l’accès au moyen des identifiants MySQL de l’opérateur et vérifie le nom du schéma, le port et l’UUID du serveur. Le compte de coordination reste inactif avant affectation. Un remplacement conserve l’ancien rattachement et active l’entrant dans la même transaction. Le rôle reste `COORDINATEUR`.

Sur la copie du jeu principal `stageensa_ext82`, Flyway a appliqué V8 et les empreintes de huit tables métier sont restées identiques. La filière QA82 a été créée puis renommée. Deux comptes ont été nommés, le remplacement a réussi et une désactivation sans remplaçant a échoué. Deux désactivations concurrentes ont ensuite donné un succès et un refus, avec un coordinateur actif restant. Une session HTTP ouverte sur QA82 a reçu HTTP 401 après révocation. Le journal de recette comporte les actions et motifs attendus.

Preuves sous `private/phase82-20261229-130406/` dans `flyway-v8.log`, `before.tsv`, `after-v8.tsv`, `cli-ext01.log` et `ext01-session.log`.

## EXT-02 — Validation des comptes étudiants

V9 conserve les droits des comptes existants en les initialisant à `VALIDE`, sans décision nominative rétroactive. Les nouvelles inscriptions sont en attente. La validation métier et l’activation du compte sont indépendantes. Les étudiants peuvent consulter le dossier, compléter leur profil et leur CV, lire les notifications et soumettre à nouveau après un refus. Le coordinateur du dossier peut prendre une seule décision par soumission. Le motif du refus, l’identité de l’auteur et le cycle de validation sont conservés dans la piste d’audit et de notification.

Sur MySQL isolé, la recette HTTP a validé les refus de doublons de numéro et d’e-mail, la candidature bloquée en attente, le refus d’une validation IID par GI, une décision unique face à deux actions opposées, le refus motivé, la correction et la nouvelle soumission, l’accès métier après validation et la révocation après désactivation. Les notifications internes ont été contrôlées. TypeScript et Vite ont également terminé. Journaux `ext02-app.log`, `ext02-http-final.log` et `ext02-vite.log`. Les envois Mailpit des nouveaux événements font partie de la recette de clôture.
