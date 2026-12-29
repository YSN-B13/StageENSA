# Phase 8.1.1 — Corrections et optimisation des performances

## Périmètre et verdict

**GO pour la clôture de la Phase 8.1.1 · 84 PASS.** RG6, F6.4, F7.4 et RG44 sont clôturées. La campagne RG44 a vérifié la panne, la reprise et l’absence de doublons pour 48 messages couvrant les 30 types d’événements. La Phase 8.1 est référencée par le commit `c979133` et sa matrice de 84 exigences. Le présent rapport conserve ses 80 résultats PASS avec leur provenance et réévalue les quatre résultats partiels. La Phase 8.2 attend une validation explicite. [Rapport de Phase 8.1](PHASE_08_01_HARD_TESTING_REPORT.md)

La cible principale est `127.0.0.1:3306/stageensa_dev`. Une copie transactionnelle et les fichiers documentaires ont servi à constituer la base de mesure `stageensa_benchmark` et la base de recette `stageensa_qa811`, toutes deux sur MySQL 26.10.0 au port 34382. Les tests Maven utilisent `stageensa_test` sur cette même instance de recette. Les scripts HTTP de la phase n’admettent que les ports de recette en boucle locale.

## Défaut de convocation et remédiation

Le test `ConventionIntegrationTest.pfeReportSchedulingNotesAndVersionedCorrection` exécuté sur les sources `c979133` avec la nouvelle assertion a échoué sur le message « Consultez la date et la salle de la soutenance dans StageENSA. ». Un participant devait rechercher son dossier pour obtenir les détails. Les convocations nouvellement produites renseignent la personne, la date et l’heure en zone `Africa/Casablanca`, la salle, le bâtiment et l’adresse du dossier. Les quatre destinataires conservent la même règle métier. Le test de concurrence vérifie les quatre notifications internes et l’égalité de leur contenu avec les quatre entrées d’outbox. Le lien interne permet de reprendre la destination après connexion. L’URL publique est configurable par `STAGEENSA_PUBLIC_URL`. [Régression Java](../../backend/src/test/java/ma/ensa/stageensa/ConventionIntegrationTest.java) · [README](../../README.md)

## Matrice des événements de notification

Les déclencheurs et destinataires ci-dessous proviennent des services de l’application. Les preuves dynamiques associées sont identifiées séparément. Les tests de la Phase 8.1 restent rattachés à `c979133`.

| Déclencheur | Événements | Destinataire attendu |
|---|---|---|
| Décision sur un compte entreprise | `ENTREPRISE_VALIDEE`, `ENTREPRISE_REFUSEE` | Compte entreprise concerné |
| Décision ou clôture d’une offre | `OFFRE_VALIDEE`, `OFFRE_REFUSEE`, `OFFRE_CLOTUREE`, `OFFRE_COMPLETE` | Entreprise propriétaire |
| Instruction d’une candidature | `CANDIDATURE_SOUMISE`, `CANDIDATURE_EN_EXAMEN`, `ENTRETIEN_PLANIFIE`, `CANDIDATURE_ACCEPTEE`, `CANDIDATURE_REFUSEE` | Entreprise pour le dépôt, étudiant concerné pour les autres événements |
| Retrait, confirmation, expiration ou annulation d’une acceptation | `CANDIDATURE_RETIREE`, `CANDIDATURE_CONFIRMEE`, `CANDIDATURE_ANNULEE`, `ACCEPTATION_EXPIREE` | Entreprise concernée pour un retrait, étudiant et entreprise du dossier pour les autres événements |
| Décision sur une convention | `CONVENTION_VALIDEE`, `CONVENTION_REFUSEE`, `CONVENTION_SIGNEE`, `CONVENTION_ANNULEE` | Étudiant et entreprise de la convention |
| Échéance avant signature | `CONVENTION_ALERTE` | Coordinateurs actifs de la filière du dossier |
| Affectation pédagogique | `ENCADRANT_AFFECTE` | Enseignant affecté |
| Décision sur un avenant | `AVENANT_APPROUVE`, `AVENANT_REFUSE` | Étudiant, entreprise et encadrant du dossier |
| Suivi du stage | `RAPPORT_RETARD`, `EVALUATION_TUTEUR` | Étudiant et encadrant pour le retard, étudiant pour l’évaluation |
| Planification et validation de PV | `SOUTENANCE_PLANIFIEE`, `PV_DISPONIBLE` | Étudiant, encadrant, président, rapporteur |
| Demande et décision de correction de note | `CORRECTION_NOTE_DEMANDEE` et décision | Coordination de la filière pour la demande, jury demandeur pour la décision |

La remise SMTP et la mise à jour MySQL de l’outbox ont des frontières transactionnelles distinctes. Si le serveur SMTP accepte la remise puis que la transaction SQL échoue, la ligne peut redevenir disponible et être renvoyée. Les clés de déduplication et les tests sur échec avant remise ne garantissent pas une remise exactement une fois après ce type d’incident. [Dispatcher SMTP](../../backend/src/main/java/ma/ensa/stageensa/notifications/OutboxMailDispatcherJob.java)

## Diagnostic de performance

La charge historique de Phase 8.1 avait relevé des P95 lecture de 529, 1 649 et 2 847 ms. Sur l’hôte de reprise, les neuf répétitions de la révision de référence respectent les seuils. La variation entre campagnes empêche d’attribuer l’écart historique aux corrections de cette phase.

Le protocole comparatif ouvre de nouvelles sessions à chaque répétition, répartit la montée sur deux secondes, puis applique 12 secondes d’échauffement et 60 secondes d’observation. Il mesure les tableaux de bord, les offres, les candidatures et les exports depuis des sessions des quatre rôles. Les seuils définis avant campagne sont P95 lecture ≤ 1 000 ms, P99 lecture ≤ 2 500 ms, P95 connexion ≤ 18 000 ms et taux d’erreur ≤ 1 %. Les sorties JSONL contiennent également les distributions par route. [Pilote de charge](../../scripts/qa/phase811/profile-load.mjs)

| Sessions | P95 lecture référence → candidat | P99 lecture référence → candidat | Débit référence → candidat | P95 connexion référence → candidat |
|---:|---:|---:|---:|---:|
| 10 | 63,78 → 29,44 ms | 106,66 → 39,01 ms | 56,03 → 58,38 req/s | 129,51 → 148,64 ms |
| 50 | 198,60 → 37,04 ms | 318,50 → 69,79 ms | 201,45 → 293,16 req/s | 163,22 → 146,37 ms |
| 100 | 417,13 → 187,28 ms | 531,18 → 286,50 ms | 233,79 → 383,97 req/s | 426,16 → 1 286,83 ms |

Médiane de trois répétitions par palier. Les deux campagnes totalisent 18 essais conformes sur 18, avec zéro erreur de connexion et de lecture. Les valeurs maximales observées sur le candidat sont 321,51 ms en P95 lecture, 532,22 ms en P99 lecture et 1 291,19 ms en P95 connexion. À 100 sessions, la moyenne de lecture médiane passe de 211,86 à 84,09 ms. Le P95 de connexion augmente durant deux des trois essais à ce palier. La phase BCrypt des connexions demeure distincte des optimisations de lecture.

Le processus Java passe de 1 233 à 950 secondes CPU cumulées sur les campagnes et le processus MySQL de 1 011 à 819. Les pointes de mémoire résidente relevées passent de 870 à 549 Mio pour Java et de 461 à 123 Mio pour MySQL. La mémoire résidente dépend également de la gestion mémoire de Windows. Les sondes et scénarios à côté de la campagne ont leurs propres journaux. Les JSONL donnent la distribution de chaque route et le même protocole a été utilisé sur le même hôte, le même schéma de mesure et le même port.

Per-route, les captures MySQL mélangent lectures, login et commandes transactionnelles. Pour 20 appels, la référence relève 459 commandes sur les candidatures, 615 sur les conventions enseignant et 379 sur le tableau de bord étudiant. Les candidatures déclenchent notamment des requêtes répétées pour les offres, entreprises et entretiens. Les conventions recherchent individuellement les pièces signées et les avenants. Les échéances du tableau étudiant chargeaient la liste des rapports, leurs commentaires et une évaluation.

Les plans `EXPLAIN ANALYZE` mesurés retrouvent l’index `idx_inscription_filiere_annee` pour le comptage d’étudiants, et les accès indexés par inscription et candidature pour les conventions. Le plan conventions examiné termine en 0,26 ms sur la copie. Les temps de ces plans et les digests de charge orientent les corrections vers le nombre de lectures. Le volume de données limite l’extrapolation des temps de plans.

Changements appliqués :

- Les listes de candidatures et de conventions chargent les associations nécessaires et regroupent les recherches d’entretiens, de conventions liées, d’avenants approuvés et de présence du document signé.
- Le tableau étudiant demande seulement la date du dernier rapport nécessaire au calcul d’échéance.
- Le contrôle de révocation par compte actif et révision de session demeure exécuté à chaque requête authentifiée. Il utilise une requête JDBC paramétrée sur la clé du compte.
- Les index existants, les tailles HikariCP et Tomcat, les règles de périmètre et la logique transactionnelle restent identiques.

Les fichiers `baseline.jfr`, `baseline-jfr-hot.txt`, `baseline-threads.txt`, `baseline-mysql-threads.tsv`, les digests et les relevés de CPU et RSS sont conservés dans le répertoire privé de preuve. Les PID de la JVM Spring et du véritable processus MySQL ont été identifiés sur leurs sockets d’écoute avant les relevés.

Les captures JFR de 155 secondes couvrent le début de chaque campagne. Le pilote MySQL apparaît dans les échantillons de CPU sur les deux versions. Les pauses GC totalisent 564 ms sur la référence et 863 ms sur le candidat durant ces captures. Les instantanés de threads Tomcat et les compteurs globaux MySQL complètent ces données.

Un essai de diagnostic distinct à 100 sessions a activé les MBeans sur le runtime isolé. Sur 52 échantillons JMX, HikariCP atteint ponctuellement 10 connexions actives et 74 demandes en attente. Tomcat atteint 91 threads occupés sur 101. Cette attente indique une pression sur les connexions disponibles à ce niveau de simultanéité. Les seuils HTTP étant atteints et la mesure n’isolant pas le coût d’un pool agrandi, les paramètres restent inchangés. Journal `pool-sample.csv`.

P95 médian par route à 100 sessions, en millisecondes :

| Route | Référence | Candidat |
|---|---:|---:|
| Candidatures | 459,98 | 188,84 |
| Conventions | 444,24 | 198,09 |
| Tableau entreprise | 358,79 | 183,81 |
| Tableau coordination IID | 403,48 | 185,78 |
| Tableau coordination GI | 388,21 | 183,41 |
| Tableau étudiant | 406,01 | 183,22 |
| Tableau enseignant | 374,77 | 179,94 |
| Soutenances | 396,34 | 183,49 |
| Export conventions | 361,01 | 181,33 |
| Export soutenances | 363,11 | 186,22 |
| Export étudiants sans stage | 374,97 | 180,02 |
| Offres | 412,40 | 185,68 |
| Recherche des offres | 380,68 | 187,74 |
| Filtre stage d’été | 453,79 | 211,13 |

Les mêmes 19 réponses JSON avant/après sont identiques, y compris sur des pages courtes, des pages suivantes, des filtres de statut et des vues IID et GI. Sur 20 appels par route, les digests MySQL évoluent comme suit. Le scénario témoin constitué de la seule connexion reste à 19 commandes. [Comparateur HTTP](../../scripts/qa/phase811/parity.mjs) · [Synthèse des mesures](../../scripts/qa/phase811/summarize-load.mjs)

| Route | Commandes sur la référence | Commandes sur le candidat |
|---|---:|---:|
| Candidatures étudiant | 459 | 219 |
| Conventions enseignant | 615 | 375 |
| Tableau de bord étudiant | 379 | 319 |
| Soutenances enseignant | 435 | 435 |
| Tableau de bord coordination IID | 316 | 316 |
| Export conventions IID | 197 | 202 |

## Preuves et limites

Les preuves privées sont sous `private/phase811-20261228-114116/`. La sauvegarde historique SQL est sous `private/phase-8-0-backup-20261226-170845/`. Le rapport ne contient aucun identifiant de connexion à MySQL.

Les droits transversaux approuvés, dont Q5, restent applicables. L’évolution de la validation étudiant, les signatures électroniques, les transitions des entretiens et les autres arbitrages relèvent de la Phase 8.2 après validation.

## Validation du candidat natif

Le Maven Wrapper 3.9.11 a achevé `clean verify -Pmysql-integration` sur une copie des sources finales. Le profil MySQL pointait exclusivement sur `127.0.0.1:34382/stageensa_test`. Le build a exécuté `npm ci`, TypeScript et Vite. Surefire a signalé 44 scénarios, dont 27 exécutés et 17 réservés au profil MySQL. Failsafe a exécuté les 34 tests MySQL avec zéro échec. Les 4 tests Vitest ont réussi et ESLint a terminé sans erreur. Journaux `final-maven.log`, `final-vitest.log` et `final-lint.log`.

Le test d’audit entreprise cherchait le refus dans la première page d’une liste générique. Une base de tests réutilisée contient des décisions horodatées dans le futur par les scénarios à horloge contrôlée. La ligne du refus recherché existait en SQL, mais la page générique ne remontait plus cette ligne. L’assertion filtre désormais le type et la décision, puis exige l’identifiant du dossier créé et son motif. [Régression comptes](../../backend/src/test/java/ma/ensa/stageensa/AccountsIntegrationTest.java)

Le JAR validé a pour SHA-256 `47DF0710A4A3CDD1D9F4F9F1D287EE5532EA9B939838171946F48DB5CE83D093`. Les premiers essais ont rencontré une erreur d’accès d’esbuild sous le bac à sable et une saturation disque lors du démarrage de Docker Desktop. Le retrait de fichiers de compilation privés régénérables et l’arrêt de Docker Desktop ont permis de poursuivre. Les sauvegardes et les sources ont été conservées.

## Preuves RG6 et F7.4

- **RG6 · PASS.** Neuf comptes fictifs des quatre rôles, dont deux coordinateurs et des propriétaires distincts, plus un client anonyme. Les 160 réponses vérifient les périmètres opposés, les refus d’accès et de mutation, les PDF, le suivi, les soutenances, les notifications, les indicateurs et les archives. Les décisions transversales approuvées sont admises dans les cas positifs. Le checksum de chacune des tables de recette et le SHA-256 de chaque fichier sont identiques avant/après. Journaux `rg6-matrix.log` et `rg6-integrity.txt`. [Matrice HTTP](../../scripts/qa/phase811/access.mjs)
- **F7.4 · PASS.** Dix-huit comparaisons intégrales sur trois exports, les deux filières, l’année active, l’année archivée et une année archivée vide. Les colonnes, identifiants, statuts, dates, accents, guillemets, séparateurs, doublons, UTF-8 sans BOM et neutralisation de formule concordent avec SQL. Trois opérations anonymes et neuf hors rôle ont été refusées. Journal `f74-csv.log`. [Contrôle CSV](../../scripts/verify-stageensa-csv.ps1)

## Application principale

Le port 8080 était libre et la sonde HTTP indisponible au constat initial. Le JAR de référence a rétabli le service pendant la recette. Le JAR final écoute sur le port 8080 et la sonde Actuator répond `UP`. Flyway a validé huit migrations. La comparaison avant/après retrouve les mêmes onze empreintes SQL, dont les tables de conventions et de PV, ainsi que les mêmes 305 empreintes des fichiers privés. Le dump historique conserve le SHA-256 `2DE4944D7288FD60CCC6074B42B5359DEBC5F3D15DE79FF78C0554443A685F9D`. Les journaux historiques disponibles ne permettent pas de dater l’arrêt initial du processus. Journal `main-final-integrity.txt`.

Le contrôle de démonstration sur la connexion JDBC effective, en lecture seule et avec le même UUID serveur, retrouve 53 clés étrangères et ouvre les 328 PDF. La répartition est de 20 étudiants IID et 20 GI. Les 328 PDF comprennent 305 fichiers et 23 documents en base. Journal `main-demo-final.log`.

## Convocation vérifiée sur HTTP et MySQL

Un dossier PFE neuf a suivi la création d’offre, la candidature, l’entretien, l’acceptation, la confirmation, la validation et la signature de convention. Le rapport final de 20 Mio a été déposé et relu avec les mêmes octets. Le PDF dépassant cette limite d’un octet a été refusé. La planification réelle a produit une convocation pour l’étudiant, l’encadrant, le président et le rapporteur. Une nouvelle demande de planification a été refusée. La vérification SQL retrouve exactement quatre destinataires avec des textes identiques dans la notification et l’outbox. Ce runtime natif de recette a l’envoi SMTP désactivé. Journaux `f64-http.log` et `f64-native-sql.log`. [Parcours HTTP](../../scripts/qa/phase81/pdf-limit.mjs)

## Parcours au navigateur

- Edge piloté par Playwright a réussi les 15 combinaisons de comptes et formats. Les vues testées ne présentent ni débordement horizontal, ni exception JavaScript, ni réponse API 5xx dans leurs traces.
- Une entreprise a publié une offre commune via le parcours de soumission et validation IID. Le refus tenté depuis la vue GI déjà ouverte a renvoyé HTTP 409 avec le message de conflit. Les étudiants IID et GI ont retrouvé l’offre. MySQL conserve l’offre 41 publiée avec les deux filières.
- La clôture depuis le tableau de bord IID a rendu l’année de recette archivée. GI ne dispose pas du contrôle de clôture. MySQL confirme `active=0`, `cloturee=1` et une date de clôture.
- L’encadrant a ajouté un commentaire, l’a retrouvé après rechargement et a ouvert un deuxième dossier. Un étudiant GI a reçu un refus en consultant la convention de l’étudiant IID.
- Le PDF signé du stage d’été IID, le PV du PFE GI et le CSV des soutenances GI archivées ont été téléchargés dans le navigateur. La convocation ouvre le dossier de soutenance depuis la notification interne et après une connexion déclenchée par son lien.
- Deux dossiers neufs ont suivi l’inscription, l’offre, le dépôt, l’entretien, la confirmation et la signature dans l’interface. Le scénario IID a poursuivi jusqu’au rapport, au commentaire et à l’évaluation. Le scénario PFE GI a ajouté un rapport final, une soutenance, les trois notes de jury, la validation du PV et le téléchargement étudiant. MySQL retrouve les conventions 23 et 24, chacune avec un rapport et une évaluation. Le PV GI version 1 enregistre 14/20.

Journaux `browser-layout.log`, `browser-publication.log`, `browser-archive.log`, `browser-details-final.log`, `browser-convocation.log`, `workflow-final-2.log` et `workflow-final-sql.log`. Le parcours temporel utilise les classes du JAR final complétées par une horloge de recette externe. Les dates dans le navigateur sont alignées sur cette horloge et les mutations visent exclusivement `stageensa_workflow811`. [Scénarios Playwright](../../scripts/qa/phase81/browser.mjs) · [Parcours complets](../../scripts/qa/phase811/workflow.mjs)

## Docker Compose

Compose v5.7.0 et Docker Engine 29.9.3 ont été utilisés. Le premier projet a rencontré un volume Docker passé en lecture seule après saturation du disque Windows. Le projet isolé `stageensa-phase811-reprise` a restauré la copie SQL et monté sa propre copie des 305 fichiers. Le conteneur MySQL 26.10.0 est sain sur son réseau privé et Flyway a validé les huit migrations.

Le JAR final est monté en lecture seule dans l’image JRE déjà présente. Son empreinte dans le conteneur est identique à celle du JAR natif validé. Spring Boot a répondu `UP` sur le port de recette 38084 après 321 secondes de démarrage, au-delà du délai initial de Compose. Une convention et une soutenance neuves ont ensuite été créées par les opérations REST. La limite du rapport PDF a été rejouée sur ce même conteneur. Journaux `compose-reprise-811.log`, `compose-final.log` et `compose-f64-http.log`.

Après redémarrage du service applicatif, la sonde répond de nouveau `UP`. Les empreintes des conventions, soutenances, jurys et rapports finaux sont identiques, ainsi que l’empreinte du volume documentaire. Journaux `compose-persistence.log`, `compose-persistence-before.txt` et `compose-persistence-after.txt`.

Mailpit écoute sur le port de recette 38085 et n’envoie aucun courriel externe. Le test a placé les quatre convocations réellement produites en tête de la file du projet isolé, qui contenait plusieurs centaines de messages issus de la copie historique. La coupure du seul conteneur Mailpit a fait échouer les quatre remises, chacune a enregistré au moins une tentative et est restée en attente. Après relance, les quatre entrées sont passées à `ENVOYEE`. Mailpit a conservé une seule copie par destinataire au premier et au second contrôle. Les quatre destinataires et les corps correspondent exactement aux notifications MySQL, en normalisant les fins de ligne de transport. Journaux `compose-smtp-811.log` et `compose-smtp-delivery.log`. [Contrôle SMTP](../../scripts/qa/phase811/verify-convocations.ps1)

## Campagne complémentaire RG44

La campagne utilise les classes et dépendances du JAR validé de `afd07e4`, dont le SHA-256 figure ci-dessus. Le scénario lit les événements métier des intégrations MySQL dans `stageensa_test`. Il déclenche les refus d’avenant et de correction de note via leurs services métier dans `stageensa_rg44`, une copie du schéma de parcours Playwright. Une notification interne existante est rapprochée de chaque entrée d’outbox par destinataire, sujet, corps et horodatage. Les listes de destinataires sont vérifiées séparément avec les relations métier en SQL.

Le scénario copie un lot complet par type d’événement dans l’outbox isolée avec un état de livraison neuf. Il conserve les clés de déduplication, les adresses fictives, les sujets et les corps. Mailpit v1.27.4 est dédié à la campagne et écoute uniquement en boucle locale. Le dispatcher transactionnel réel est appelé explicitement, sans exécution planifiée concurrente. Pendant la coupure, chaque lot de 20 lignes au maximum est mis de côté après vérification de son premier échec, puis réintégré avant la reprise. La mise de côté sert uniquement à sélectionner le lot suivant sur cette copie.

La comparaison Mailpit utilise l’ensemble de la boîte de recette et vérifie une adresse unique par message, le sujet et le corps UTF-8, avec normalisation des fins de ligne SMTP. Elle compare ensuite les identifiants Mailpit après deux passages supplémentaires du dispatcher. Le scénario couvre une panne avant remise et une reprise avant la limite de cinq tentatives. Le cas d’une panne transactionnelle après acceptation SMTP conserve le risque de doublon décrit ci-dessus.

Les 48 messages sont restés `EN_ATTENTE` avec exactement une tentative échouée durant la panne. Après redémarrage de Mailpit, les 48 sont passés à `ENVOYEE` et leurs destinataires et contenus concordent avec MySQL. Les deux passages suivants ont conservé exactement les mêmes 48 identifiants dans Mailpit. La campagne comprend les 29 types restant à vérifier et les convocations déjà validées.

La base principale a été vérifiée en lecture seule après la campagne. Les empreintes de onze tables métier, des 305 fichiers privés et du dump historique concordent avec la référence. Les conventions et PV enregistrés en base sont inclus dans cette comparaison. La sonde du port 8080 répond `UP`.

Les preuves restent sous `private/phase811-20261228-114116/rg44-evidence-2/`. Le répertoire contient le manifeste JSON issu de MySQL et les résultats par événement, ainsi que les traces d’exécution du dispatcher et de Mailpit. [Scénario Java](../../scripts/qa/phase811/Rg44Replay.java) · [Vérificateur Mailpit](../../scripts/qa/phase811/verify-rg44-replay.ps1)

### Résultats Mailpit par événement

| Événement | Remis | Panne | Reprise | Doublons |
|---|---:|---|---|---:|
| `ACCEPTATION_EXPIREE` | 2 | PASS | PASS | 0 |
| `AVENANT_APPROUVE` | 3 | PASS | PASS | 0 |
| `AVENANT_REFUSE` | 3 | PASS | PASS | 0 |
| `CANDIDATURE_ACCEPTEE` | 1 | PASS | PASS | 0 |
| `CANDIDATURE_ANNULEE` | 2 | PASS | PASS | 0 |
| `CANDIDATURE_CONFIRMEE` | 2 | PASS | PASS | 0 |
| `CANDIDATURE_EN_EXAMEN` | 1 | PASS | PASS | 0 |
| `CANDIDATURE_REFUSEE` | 1 | PASS | PASS | 0 |
| `CANDIDATURE_RETIREE` | 1 | PASS | PASS | 0 |
| `CANDIDATURE_SOUMISE` | 1 | PASS | PASS | 0 |
| `CONVENTION_ALERTE` | 1 | PASS | PASS | 0 |
| `CONVENTION_ANNULEE` | 2 | PASS | PASS | 0 |
| `CONVENTION_REFUSEE` | 2 | PASS | PASS | 0 |
| `CONVENTION_SIGNEE` | 2 | PASS | PASS | 0 |
| `CONVENTION_VALIDEE` | 2 | PASS | PASS | 0 |
| `CORRECTION_NOTE_APPROUVEE` | 1 | PASS | PASS | 0 |
| `CORRECTION_NOTE_DEMANDEE` | 1 | PASS | PASS | 0 |
| `CORRECTION_NOTE_REFUSEE` | 1 | PASS | PASS | 0 |
| `ENCADRANT_AFFECTE` | 1 | PASS | PASS | 0 |
| `ENTREPRISE_REFUSEE` | 1 | PASS | PASS | 0 |
| `ENTREPRISE_VALIDEE` | 1 | PASS | PASS | 0 |
| `ENTRETIEN_PLANIFIE` | 1 | PASS | PASS | 0 |
| `EVALUATION_TUTEUR` | 1 | PASS | PASS | 0 |
| `OFFRE_CLOTUREE` | 1 | PASS | PASS | 0 |
| `OFFRE_COMPLETE` | 1 | PASS | PASS | 0 |
| `OFFRE_REFUSEE` | 1 | PASS | PASS | 0 |
| `OFFRE_VALIDEE` | 1 | PASS | PASS | 0 |
| `PV_DISPONIBLE` | 4 | PASS | PASS | 0 |
| `RAPPORT_RETARD` | 2 | PASS | PASS | 0 |
| `SOUTENANCE_PLANIFIEE` | 4 | PASS | PASS | 0 |

## Critères de sortie

| Critère | Résultat |
|---|---|
| RG6 · autorisations | PASS |
| F6.4 · convocations de soutenance | PASS |
| F7.4 · exports CSV | PASS |
| RG44 · notifications et SMTP | PASS, 30 types et 48 messages |
| 10, 50 et 100 sessions avec les seuils initiaux | PASS, neuf répétitions sur le candidat |
| Huit parcours Playwright | PASS |
| Build Maven, MySQL et frontend | PASS |
| JAR natif et conteneur Compose | PASS, empreintes identiques |
| Application principale, données et 328 PDF | PASS |

Les tests ciblés n’ont confirmé aucun nouveau défaut P0 ou P1 sur les parcours couverts après correction de la convocation. La campagne RG44 valide la reprise et l’absence de doublons dans les conditions testées.

Les seuils de charge restent ceux de la Phase 8.1. En cas d’augmentation du volume ou du trafic, le diagnostic peut cibler les requêtes répétées de la liste de soutenances et la file d’attente HikariCP mesurée à 100 sessions.
