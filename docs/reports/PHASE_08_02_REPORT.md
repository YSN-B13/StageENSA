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

## Recette de non-régression

| Contrôle | Résultat constaté |
|---|---|
| `mvnw.cmd -Pmysql-integration clean verify` | PASS. Surefire a exécuté 28 tests et réservé 17 cas au profil MySQL. Failsafe a exécuté 35 tests sur MySQL réel, sans échec ni saut. Après deux échecs H2, le filtre de session et son scénario de test ont été corrigés dans `c5ce551`. |
| TypeScript, ESLint, Vitest, Vite | PASS. Le build Maven a compilé le frontend. ESLint a terminé avec succès et 4 tests Vitest ont réussi. |
| Playwright | PASS sur 15 contrôles d’affichage des quatre rôles, sur ordinateur, tablette et mobile. Le scénario 8.2 a également actionné le filtre PFE sur mobile et approuvé la première version d’une convention via l’interface, sans erreur JavaScript. Captures `browser/gi-tableau-pfe-mobile.png` et `browser/gi-approbation-etudiante.png` sous le dossier de preuves privé. |
| Flyway et restauration | PASS sur le dump de référence restauré dans `stageensa_perf82`. V8 à V12 ont été appliquées. Les 19 versions historiques de PDF contrôlées correspondent à leur SHA-256, sans écart. |
| Autorisations et concurrence | PASS sur les 160 requêtes de la matrice HTTP RG6 de 8.1.1, rejouées sur le candidat. Les scénarios de concurrence ciblés et les tests d’intégration MySQL ont réussi. |
| CSV | PASS. `scripts/verify-stageensa-csv.ps1` a comparé intégralement 18 exports à l’oracle MySQL, avec IID, GI, année active, archivée et vide. Le scénario a vérifié les accents, les formules CSV neutralisées, les colonnes, les dates, l’UTF-8 et les refus des trois autres rôles et des sessions anonymes. |
| Docker Compose | PASS. MySQL et Mailpit sains. Une première construction s’est interrompue à l’export de l’image. La relance depuis le Dockerfile a réussi. Le JAR Maven monté en lecture seule dans une première recette Compose correspond au SHA-256 attendu. Actuator a répondu `UP` pour le conteneur reconstruit sur les volumes du seed, avec les 100 candidatures, 20 conventions, 13 migrations et 305 PDF privés attendus. |

Le JAR testé et monté dans le conteneur a pour empreinte SHA-256 `A146625B0E43279439606F8FD9953B1D5645500885378ED4A37556D82B890369`.

Les quatre rôles se connectent sur l’image reconstruite depuis le Dockerfile, port local 38093. Les 257 entrées de classes applicatives, migrations Flyway et ressources HTML, JavaScript et CSS comparées dans son JAR sont identiques à celles du JAR Maven local.

Le seed natif sur `stageensa_demo_p82a` a chargé les données dans un schéma vierge. Le vérificateur 8.0 attendait encore huit migrations et a initialement arrêté les contrôles après le chargement. Après mise à jour, le contrôle indépendant en lecture seule a validé les treize migrations, les quantités, 66 contraintes de clé étrangère et 328 PDF lisibles, dont 305 fichiers et 23 documents en base. Il contrôle aussi l’autorisation de publication pour chaque candidature et les empreintes des PDF de convention.

Le chargement Compose a reproduit les volumes et les états sur un autre schéma vierge, avec 66 clés étrangères contrôlées et 328 PDF lisibles à la fin du chargement.

## Performance

Le pilote de la Phase 8.1.1 a été réexécuté sur le clone MySQL `stageensa_perf82`, port HTTP 38081, avec trois répétitions par palier, 12 secondes d’échauffement et 60 secondes de mesure. Les seuils restent P95 lecture ≤ 1 000 ms, P99 lecture ≤ 2 500 ms, P95 connexion ≤ 18 000 ms et taux d’erreur ≤ 1 %. Les durées ci-dessous sont les médianes des trois répétitions.

| Sessions | P95 lecture | P99 lecture | P95 connexion | Débit | Erreurs | Conformité |
|---:|---:|---:|---:|---:|---:|---|
| 10 | 329,36 ms | 621,43 ms | 821,52 ms | 34,12 req/s | 0 % | 3/3 |
| 50 | 732,48 ms | 1 091,73 ms | 2 147,19 ms | 104,56 req/s | 0 % | 3/3 |
| 100 | 1 733,08 ms | 2 317,18 ms | 4 045,24 ms | 80,73 req/s | 0 % | 0/3 |

À 100 sessions, les P95 de lecture sont 1 898,41 ms, 1 733,08 ms et 1 462,03 ms. Le troisième essai montre un ralentissement sur les 14 routes testées. Le P95 varie de 1 341,94 ms pour le tableau entreprise à 1 557,21 ms pour la liste d’offres. Les deux routes coordinateur sont à 1 531,99 ms et 1 404,37 ms. La mesure ne permet pas d’attribuer le ralentissement à une nouvelle requête ni de comparer directement cette campagne à l’hôte de reprise de 8.1.1. Les sorties par route sont dans `perf/final-load.jsonl`.

Après la première campagne et les constructions Docker les plus coûteuses, le palier de 100 sessions a été rejoué avec les mêmes durées, le même processus Java et les seuils inchangés. Les trois essais passent. Les P95 de lecture sont 348,28 ms, 292,08 ms et 267,31 ms. Le P99 de lecture médian est 354,94 ms, le P95 de connexion médian est 1 082,59 ms et le débit médian est 278,44 req/s, sans erreur. Les deux campagnes restent au dossier. Le contraste établit que la conformité à 100 sessions dépend des conditions de mesure observées. Il ne permet pas d’attribuer à un seul processus la saturation de la première campagne. Journal `perf/recheck100-load.jsonl`.

## Préservation des données

Les mutations et migrations ont ciblé les instances de recette. Les 305 PDF stockés sur disque dans `stageensa-uploads` correspondent octet pour octet au manifeste de la Phase 8.1.1. Les PDF conservés en base et la présence des seules filières IID et GI sur la base principale n’ont pas pu être revérifiés par une connexion MySQL locale authentifiée. La sauvegarde historique du schéma principal conserve son empreinte `2DE4944D7288FD60CCC6074B42B5359DEBC5F3D15DE79FF78C0554443A685F9D`.

## Notifications 8.2

La recette a sélectionné 19 messages issus des vrais scénarios HTTP des EXT-02 à EXT-05. Ils avaient tous une notification interne correspondante. Une panne avant remise a laissé les 19 messages en attente, avec une tentative enregistrée. Après reprise, l’outbox a finalement enregistré 19 états `ENVOYEE`. La comparaison avec l’API Mailpit a retrouvé les 19 corps et destinataires attendus, pour 21 messages physiques. Une validation étudiante et un refus d’autorisation entreprise par filière ont chacun été reçus deux fois après des délais SMTP dépassés. Les journaux établissent la remise répétée, sans isoler l’instant exact du premier acquittement. Un délai de réponse SMTP peut laisser l’application sans certitude sur l’acceptation du message. Les deux dernières relances du job n’ont trouvé aucun de ces messages en attente.

Preuves privées `mail-manifest.json`, `mail-phase82.log`, `mail-phase82-retry.log` et `mailpit-phase82-match.json`. Le constat couvre les 19 messages sélectionnés. Il reste à couvrir l’ensemble des événements des extensions, notamment l’absence à un entretien, et à décider du traitement des doublons liés à une remise ambiguë.

## Verdict

| Extension | Statut de recette | Limite restante |
|---|---|---|
| EXT-01 | PASS | Administration, concurrence et révocation vérifiées avec une troisième filière de recette. |
| EXT-02 | PARTIAL | Décisions et périmètre vérifiés. Une notification de validation a été remise en double pendant la reprise SMTP. |
| EXT-03 | PARTIAL | Les décisions indépendantes, la visibilité et les places communes sont vérifiées. Un refus de recrutement a été remis en double. |
| EXT-04 | PARTIAL | Cycle, révision concurrente et contrôle des décisions vérifiés. La remise de l’événement d’absence reste à éprouver. |
| EXT-05 | PARTIAL | Circuit manuel et trois approbations exercés. La couverture navigateur est ciblée sur le consentement et la consultation du PDF. |
| EXT-06 | PASS | Oracle IID/GI, filtre de stage, contrôle d’accès et exports CSV vérifiés. |

**NO-GO.** Les six extensions sont présentes et des preuves ciblées existent pour chacune. Le palier de charge à 100 sessions passe au second essai de campagne. Deux remises SMTP sont dupliquées et la non-régression exhaustive des 84 exigences n’est pas établie pour ce candidat. Les essais isolés ne donnent pas l’autorisation de migrer la base principale.
