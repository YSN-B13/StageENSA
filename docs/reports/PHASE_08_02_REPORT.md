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

## EXT-03 — Autorisations et publications par filière

V10 matérialise les autorisations entreprise et les décisions de publication pour chaque révision d’offre. La reprise sur la copie a produit 39 autorisations héritées et 48 rattachements historiques de publication dont 42 validés, 2 en attente et 4 refusés. Aucun ancien auteur n’a été attribué. Les empreintes de neuf tables historiques étaient identiques de part et d’autre de V10. QA82 est une filière créée uniquement sur cette copie au titre d’EXT-01.

Le scénario HTTP vérifie une autorisation IID et un refus GI simultanés pour une même entreprise, le rejet HTTP 409 d’une seconde décision dans GI, une demande ultérieure sur QA82 et l’interdiction de créer une offre pour une filière non autorisée. Une entreprise autorisée dans les deux filières publie une offre unique. Seul le catalogue IID la montre après l’approbation IID et le refus GI. La capacité commune de deux places est conservée. La compilation Java et TypeScript/Vite ont réussi. Journaux `flyway-v10.log`, `backfill-v10.tsv`, `checksums-v10.tsv`, `ext03-vite.log` et `ext03-http.log`.

## EXT-04 — Cycle des entretiens

V11 préserve les dossiers déjà décidés sans leur attribuer de présence. Les rendez-vous historiques des candidatures encore au statut ENTRETIEN restent planifiés. Le verrou de l’offre sérialise les transitions et la révision détecte deux modifications concurrentes du même rendez-vous. L’heure d’affichage est celle du Maroc. Les modifications écrivent une ligne d’historique et émettent un événement interne et d’outbox propre à la révision.

Sur la copie MySQL 34382, Flyway a appliqué V11 et les huit sommes de contrôle des autres tables historiques concordaient. `node scripts/qa/phase82/interviews.mjs` a exercé la candidature 103 via HTTP et vérifié cinq entrées d’historique, deux décisions prématurées refusées, une annulation puis deux replanifications, un conflit HTTP 409 en concurrence et l’acceptation après réalisation. Le test d’intégration couvre aussi le refus après absence. La livraison SMTP des nouveaux événements reste à vérifier.

## EXT-05 — Approbation électronique interne

V12 conserve les PDF déjà validés en version 1 et ne crée aucune approbation historique. Une approbation est liée au compte authentifié, au rôle, à la version et au SHA-256 du PDF conservé. Les transactions verrouillent la même convention pour l’approbation, le changement de version et le dépôt signé manuellement. Une nouvelle version conserve les preuves antérieures et exige de nouvelles approbations. Le PDF final reprend le document approuvé et une page récapitulative. Le circuit de dépôt manuel de F4.5 reste disponible.

Sur MySQL isolé, `node scripts/qa/phase82/convention-approvals.mjs` a vérifié le hash, l’accès par filière, le refus du rôle enseignant et du consentement absent, le rejeu d’une ancienne version, la concurrence entre les deux dernières parties, le passage de la convention 14 à SIGNEE et la conservation octet pour octet du PDF de la version 1.

## EXT-06 — Pilotage des filières

Le filtre d’année s’applique à la cohorte inscrite. Le filtre de stage agit sur les placements, les offres et les dossiers concernés. Les autorisations entreprise s’apprécient au niveau de la filière. Les graphiques d’offres comptent les publications approuvées dans cette filière. Les résultats de soutenance retiennent le dernier PV validé. Le calcul des retards reprend la fenêtre de suivi et le dernier avenant approuvé. Les routes et formats CSV existants sont conservés.

L’oracle `scripts/qa/phase82/dashboard-oracle.sql` et le scénario HTTP `scripts/qa/phase82/dashboard.mjs` concordent sur 16 combinaisons, faisant varier IID, GI, l’année et le type de stage. Ils comparent les inscrits, les placements distincts, RG47, les étudiants sans stage, les offres publiées, les autorisations d’entreprise et le total des soutenances. Le scénario vérifie aussi que le tableau coordinateur refuse un étudiant.
