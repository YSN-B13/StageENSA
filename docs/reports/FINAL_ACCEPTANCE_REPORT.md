# Recette académique finale — StageENSA

## Phase 9 — Préparation de StageENSA v1.0.0

### Git et confidentialité

Au départ, `main` pointait sur `4f03ff5`, avec un arbre propre, 14 commits d’avance et aucun retard sur `origin/main`. Le remote `origin` correspond à `YSN-B13/StageENSA`. La lecture de GitHub a confirmé la tête distante `34f5710`. Le tag historique `legacy-wildfly-v7` pointe localement sur `950339e`. Les références `legacy-wildfly-v7` et `v1.0.0` étaient absentes sur le remote lors de l’audit. La recette 8.3 reste référencée par `4f03ff5`.

L’audit a parcouru les 25 commits accessibles des références locales et distantes présentes, dont 799 blobs. Les recherches couvrent les signatures de clés et jetons, les affectations d’identifiants, les chemins de données privées, les sauvegardes et les configurations locales. Aucun des 328 PDF historiques comparés par SHA-256 ne correspond à un PDF dans Git. Les répertoires privés, les sorties de build, les fichiers de configuration locale et les volumes de données sont exclus de la distribution. Les anciens chemins absolus relevés dans l’archive de documentation décrivent des vérifications historiques.

**Publication bloquée.** Une ancienne révision de `config/stageensa-local.properties.example`, présente dans l’historique de `origin/main`, contient une valeur qui correspond au mot de passe MySQL actif du fichier de configuration principal. Les variables MySQL du compte applicatif et de `root` dans le `.env` local contiennent la même valeur. Le blob concerné est `ae7b489262fcb624b9cd23fda6ac59dca2fd43e1`. La valeur a été supprimée du modèle courant. L’historique est conservé. Une recherche générique Gitleaks n’a pas détecté cette valeur. La comparaison confidentielle avec la configuration locale a établi le rapprochement.

La remise en état nécessite de révoquer ou remplacer le mot de passe concerné partout où il est réutilisé, de mettre à jour les configurations privées et de confirmer que l’ancienne valeur a perdu ses accès. Le traitement de l’historique distant nécessite une décision séparée du propriétaire du dépôt, avec prise en compte des copies déjà distribuées. La publication attend cette décision et une autorisation explicite.

`npm audit` signale un avis modéré sur `minimatch`, dépendance transitive de l’outillage de développement. `npm audit --omit=dev` retourne zéro avis. Le JAR embarque les fichiers compilés par Vite. Le verrou de dépendances du candidat validé a été conservé. [Avis GHSA-p9q2-3w37-w9wr](https://github.com/advisories/GHSA-p9q2-3w37-w9wr)

### Distribution et portabilité

Les copies de test proviennent de `git archive 4f03ff5`, avec les changements de préparation de la version. Le build Windows utilise un cache Maven et un cache npm vierges, un JDK 25.0.5, Node 22.23.3 et MySQL 26.10.0 dédié. `mvnw.cmd -B -ntp -Pmysql-integration clean verify` passe, avec 29 tests Surefire exécutés, 17 réservés au profil d’intégration et 35 tests Failsafe réussis. TypeScript, ESLint, les quatre tests Vitest et Vite passent. Voir `windows-build.log`, `windows-typecheck.log`, `windows-lint.log` et `windows-test.log`.

Le workflow `.github/workflows/ci.yml` passe `actionlint`. Les commandes de CI ont été rejouées dans un conteneur Linux via Docker Desktop, avec Temurin 25.0.1, Node 22.23.3 et un service MySQL 26.10.0 distinct. Le script de droits MySQL du workflow et `./mvnw -B -ntp -Pmysql-integration clean verify` passent, avec les mêmes 29 tests Surefire et 35 tests Failsafe réussis. TypeScript, ESLint, les quatre tests Vitest et Vite passent. La première exécution complète a été interrompue par la résolution DNS de Maven Central. La relance a réutilisé le cache Maven créé par le build Windows. Vérification locale terminée. L’exécution hébergée sur GitHub reste à faire après publication. Voir `actionlint-status`, `linux-ci-final.log` et `linux-ci-retry.log`.

Le JAR natif et l’image Compose reconstruite sans cache ont chacun démarré sur un schéma et un stockage documentaire neufs. Les modes `--charger-donnees-fictives` et `--verifier-donnees-fictives` ont validé les 13 migrations et les 328 PDF du jeu fictif. Compose a démarré MySQL, l’application et Mailpit sur un projet et des volumes isolés. Les deux applications de test ont répondu `UP`. Les 13 captures de la galerie proviennent exclusivement du jeu fictif isolé. La base principale a été contrôlée en lecture seule. Les empreintes de ses 305 fichiers et de ses 23 PDF stockés en base concordent avec la référence 8.3. Voir `native-seed-*`, `compose-seed-*`, `compose-start.log`, `gallery-final.log` et `main-pdf-integrity.log`.

| Archive 1.0.0 | SHA-256 |
|---|---|
| `stageensa.jar` de distribution | `6de7d95762421dfdefc3f3b8022a45086fdd10caff0c596b7262a1743e8ab983` |
| JAR extrait de l’image Compose | `c5d65f939ca51ce6cf8086ad8d29067cf42a6a01a473c2497c85414acefea74e` |

Les archives ont des empreintes distinctes et leurs 347 entrées applicatives et de dépendances comparées sont identiques. La comparaison avec le JAR de recette 8.3 concorde aussi sur ces 347 entrées après normalisation des fins de ligne de trois scripts SQL. Aucun code métier n’a changé depuis la recette 8.3. Son bilan reste de 84 exigences et six extensions validées et neuf essais de performance conformes. Voir `parity-v100.log` et la [matrice de traçabilité](../design/REQUIREMENTS_TRACEABILITY.md).

Les preuves de cette vérification sont conservées localement sous `private/phase09/`. macOS est documenté et n’a pas été testé. La recette 8.3 atteste le GO technique et fonctionnel. La validation académique est distincte.

**Phase 9** · Préparation locale et vérifications de distribution conformes. Publication GitHub bloquée jusqu’à la révocation du secret exposé, à la décision sur l’historique et à l’autorisation de publication.

## Phase 8.3 — Recette finale et stabilisation

La phase part de `a27cb1c` sur `main`, dont l’arbre Git était propre. Le point de retour historique est `17b4c25`. Les opérations métier et les migrations de recette utilisent des instances MySQL de boucle locale dédiées. Le gel fonctionnel couvre les sept modules et les six extensions.

### Investigation SMTP

| Outbox | Clé unique | Échecs enregistrés le 29 décembre 2026 (UTC) | Remises observées | Horodatage `sent_at` (UTC) |
|---|---|---|---:|---|
| 477 | `ETUDIANT_VALIDE_43_2` | 14:05:11.766 et 14:05:31.529 | 2 | 14:26:05.889950 |
| 513 | `ENTREPRISE_REFUSEE_FILIERE_65` | 14:05:11.783 et 14:06:11.233 | 2 | 14:26:18.395152 |

L’inventaire de Phase 8.2 contient une ligne d’outbox par clé pour ces deux événements. Chacune a enregistré deux échecs avant l’état final. Les journaux montrent les premiers échecs pendant la panne, puis les seconds dans le même processus Java au retour du récepteur. Le premier lanceur utilisait 650 ms pour la connexion et 3 000 ms pour la lecture et l’écriture. Le lanceur de reprise utilisait 10 000 ms pour la connexion et 15 000 ms pour la lecture et l’écriture. Les journaux indiquent `MailSendException` et ne capturent ni la commande SMTP en attente ni l’instant de l’acquittement. Le rapprochement avec Mailpit établit 21 remises physiques pour 19 messages attendus. Voir les journaux historiques `mail-phase82.log`, `mail-phase82-retry.log`, `mail-outbox-final.tsv` et `mailpit-phase82-match.json` sous `private/phase82-20261229-130406/`.

La transaction métier écrit la notification et l’outbox ensemble. Le dispatcher historique détenait les verrous pessimistes du lot jusqu’à la fin de sa transaction, y compris pendant les échanges SMTP. Le premier rejeu isolé 8.3 a vérifié 1 472 remises sur 34 types sans doublon avec deux contextes Spring et après redémarrage. Le deuxième rejeu a déclenché un interblocage MySQL `1213` entre deux dispatchers, conservé dans `smtp-corpus-final.log`. La correction sélectionne les identifiants, puis verrouille et relit chaque ligne dans sa propre transaction avant l’envoi. Un message déjà traité est ignoré sous verrou.

Le test SMTP sur boucle locale fait recevoir le corps au serveur sans retourner son acquittement. L’ancien code a échoué sur l’égalité des deux `Message-ID`. La correction utilise un identifiant stable, journalise le numéro d’échec et conserve `SMTP_RESULTAT_INCERTAIN` en base. Les trois délais SMTP sont configurables. Les valeurs par défaut de trois secondes, la cadence de trente secondes et le plafond de cinq échecs sont conservés.

Le JAR corrigé a remis **1 585 messages sur 38 types** au récepteur local. Le corpus contient les 30 types historiques et huit types supplémentaires. La comparaison a vérifié les destinataires, sujets, corps et identifiants de chaque remise. La panne avant acceptation a laissé 20 lignes en attente, chacune avec un échec enregistré. La reprise avec deux dispatchers, puis un nouveau contexte Spring et deux passages supplémentaires, a conservé exactement une remise par ligne du corpus, sans interblocage observé. Les clés étaient présentes et uniques dans les trois schémas sources des tests. Les approbations individuelles sont historisées dans l’audit. Le circuit électronique émet `CONVENTION_NOUVELLE_VERSION` lors d’une nouvelle version et `CONVENTION_SIGNEE` au terme des trois approbations. Voir `smtp-corpus-lock-final.log`, `smtp-wire-lock-final.jsonl` et le test Java `OutboxMailDispatcherJobTest`.

Une remise peut être dupliquée si le relais accepte le message puis perd l’acquittement, ou si l’application s’arrête avant le commit de la ligne. Le `Message-ID` stable permet le rapprochement. La déduplication physique dépend du relais. **Le risque résiduel a été explicitement accepté pour la livraison.**

### Sauvegarde et répétition de la migration

La connexion authentifiée de lecture identifie MySQL Community Server 26.10.0, port `3306`, UUID `b6dcbf12-d88c-11f1-ae51-84a93eaeb252`, schéma `stageensa_dev`. L’inventaire d’origine comporte 40 étudiants, les filières GI et IID, huit migrations appliquées, 305 PDF sur disque et 23 PDF en base.

La sauvegarde se trouve dans `private/phase83/backup-main-20261229-204408/`. Le dump SQL a été repris avec `--skip-masking-policies` pour le compte dédié MySQL 26.10. L’export utilise `--single-transaction --no-tablespaces --set-gtid-purged=OFF --hex-blob --skip-add-drop-table`.

| Fichier | SHA-256 |
|---|---|
| `stageensa_dev-verified.sql` | `F8861AB1E88A25AA7FA91EF6A1F100B0AFAD2B25D42AB381733CB55D76ABBD47` |
| `documents.sha256` | `2149DAA14748E982A46330AF2B3C1CC3CA8C4A65F60504C95903106EA7D3C9D1` |

Sur `127.0.0.1:34383/stageensa_restore83`, la restauration et Flyway V8 à V12 ont réussi. Les 40 dossiers ont le statut `VALIDE`, aucune des 26 autorisations d’entreprise héritées attendues ne manque, et les 19 PDF de convention versionnés conservent leur empreinte. Les conventions et PV historiques, leurs notes et leurs empreintes, les identités, rôles et activations des comptes ont concordé avant et après. Les clés étrangères passent de 53 à 66. PDFBox a ouvert les 328 documents. Les oracles et journaux sont sous `private/phase83/`.

**Autorisation de migration reçue, sous condition de recette conforme.** Avant la bascule, arrêter les écritures et confirmer que les données principales correspondent encore à l’inventaire et à la sauvegarde. En cas d’échec, conserver l’état post-migration, restaurer le SQL et les documents ensemble sur une cible dédiée, vérifier leurs empreintes et démarrer le JAR de référence avant redirection. Réconcilier les éventuelles écritures intervenues après la bascule.

Le retour arrière a été répété avec la sauvegarde de la phase et le JAR de référence `17b4c25` d’empreinte `47DF0710A4A3CDD1D9F4F9F1D287EE5532EA9B939838171946F48DB5CE83D093`. Sur `stageensa_rollback83`, Actuator a répondu `UP` sur le port 38158. Le schéma restauré contient huit migrations, 40 étudiants, les deux filières et les 328 PDF. Voir `rollback-validated.log`.

### Construction et installation

| Contrôle | Résultat |
|---|---|
| Maven Wrapper 3.9.11, Oracle JDK 25.0.5 | PASS. `mvnw.cmd -o -B -ntp -Pmysql-integration clean verify` avec cache local et schéma test vierge sur `34384`. 29 tests Surefire exécutés, 17 cas réservés à MySQL, 35 tests Failsafe réussis. Journal `final-lock-maven-r2.log`. |
| Frontend | PASS. TypeScript et Vite lors du build Maven final. Quatre tests Vitest et ESLint réussis sur les mêmes sources frontend. |
| Installation native | PASS. Seed du JAR final sur `stageensa_demo_final`, treize migrations, 40 étudiants, 15 entreprises, 40 offres, 100 candidatures, 66 clés étrangères et 328 PDF lisibles. |
| Docker Compose | PASS. Installation vierge du seed avant le démarrage de l’application, puis reconstruction et démarrage de l’image corrigée sur ces volumes. MySQL, Mailpit et Actuator sains. Les 347 entrées applicatives et de dépendances concordent octet pour octet. |

SHA-256 du JAR natif `AC1AF5E1F35F510A10E9EB777C0698D5A0FA75CFF5FC72470BCF112CC16C2901`. SHA-256 du JAR embarqué dans l’image `7958DBB1F92E81F312635A063D25F33CEF4DC5CE3145D8B80F2621F511872BCC`. Voir `jar-final-parity.log`. Le fichier `target/stageensa.jar.sha256` permet de vérifier le livrable natif.

### Parcours et oracles

Playwright a vérifié les quatre rôles sur trois formats, le stage d’été IID avec dépôt manuel, le PFE GI avec trois approbations et PDF final, les rapports, l’évaluation et le PV à 14/20. Le contrôle MySQL du PFE retrouve les trois approbations de la convention 23, un PDF final de 52 674 octets et le PV correspondant. L’incident d’accès au chemin réel des PDF sous le bac à sable Windows a été reproduit puis levé sur le serveur de recette. Les résultats restent dans `browser-workflow-final.log`. L’inscription d’entreprise dans les deux filières et les décisions opposées ont réussi dans Playwright. L’offre commune a été publiée en IID et refusée en GI, avec catalogue, filtres combinés et pagination contrôlés sur le JAR final. Une année fictive a été clôturée dans l’interface avec vérification MySQL.

Le JAR final a réussi 160 contrôles HTTP d’accès et la comparaison de 17 indicateurs et six graphiques sur 24 combinaisons dont huit cohortes vides. Le contrôle HTTP a téléchargé à l’identique 20 971 520 octets et refusé 20 971 521 octets. La convocation a été contrôlée avec le créneau, la salle et les destinataires du jury. Les six extensions et les 84 exigences originales figurent dans deux tableaux de la [matrice](../design/REQUIREMENTS_TRACEABILITY.md).

Les 18 exports du JAR final correspondent ligne par ligne à l’oracle MySQL. La fixture crée une valeur ressemblant à une formule, avec accent, point-virgule et guillemets, puis restaure l’identité fictive après le contrôle. L’oracle appelle le client MySQL avec SQL explicite en argument. Les résultats intermédiaires incomplets du transport par entrée standard restent dans les journaux. Les accès des trois autres rôles et des sessions anonymes ont été refusés. Voir `exports-csv-final-verified.log` et `browser-smoke-final-r2.log`.

### Performance du JAR final

Les neuf essais ont utilisé `profile-load.mjs` sur le JAR natif corrigé, le schéma isolé `stageensa_restore83` et 14 routes. Chaque répétition comprend 12 secondes d’échauffement et 60 secondes de mesure. La JVM de recette est limitée à quatre processeurs actifs. Les constructions Docker, le seed et les essais SMTP étaient terminés avant la mesure. Les valeurs du tableau sont les pires des trois répétitions par palier.

| Sessions | P95 lecture (ms) | P99 lecture (ms) | P95 connexion (ms) | Erreurs de lecture et de connexion | Conformité |
|---:|---:|---:|---:|---:|---:|
| 10 | 32,80 | 50,65 | 187,55 | 0 % | 3/3 |
| 50 | 67,38 | 129,96 | 180,32 | 0 % | 3/3 |
| 100 | 219,25 | 298,85 | 901,94 | 0 % | 3/3 |

Seuils maintenus à 1 000 ms, 2 500 ms, 18 000 ms et 1 %. Mesures brutes et relevés de ressources dans `private/phase83/perf-final/`. Les compteurs de processus MySQL n’ont pas été exploitables sur cet hôte. Les latences et taux d’erreur proviennent du pilote HTTP. Les essais non conformes à 100 sessions de la [Phase 8.2](PHASE_08_02_REPORT.md#performance) restent au dossier.

### Déploiement principal et verdict

Le 30 décembre 2026, les contrôles avant bascule ont retrouvé le port 8080 libre et les inventaires de la sauvegarde. Le JAR final a appliqué V8 à V12 sur `stageensa_dev`, portant l’historique à treize migrations. Les 40 étudiants sont restés validés et les 26 autorisations héritées ont été retrouvées. La sonde Actuator a répondu `UP`. Cinq comptes fictifs couvrant les quatre rôles et les deux filières ont accédé à leurs tableaux de bord.

Le premier processus Spring Boot a été arrêté proprement via l’administration JMX locale, activée pour cette vérification. Le redémarrage du JAR a confirmé Actuator `UP`, les cinq connexions et la persistance des 328 PDF historiques. Les 305 empreintes des fichiers et les 23 empreintes des PDF MySQL concordent avec la sauvegarde. La base et les sauvegardes ont été conservées. Les preuves locales figurent dans `main-migration.log`, `main-flyway-final.tsv`, `main-restart.log` et `main-restart-smoke.log` sous `private/phase83/`.

**GO pour la livraison locale.** Les [84 exigences originales et six extensions](../design/REQUIREMENTS_TRACEABILITY.md) sont PASS. Les neuf essais de charge sont conformes, l’installation est reproductible et aucun défaut P0 ou P1 n’est ouvert. Le risque SMTP résiduel a été accepté. L’application principale est disponible sur [127.0.0.1:8080](http://127.0.0.1:8080/). La préparation de la release GitHub reste soumise à la validation humaine.

### Recette historique du candidat autonome

Cette recette documente la référence autonome `7088f3d`. Les résultats obtenus après la refonte UI et le nettoyage figurent dans le [rapport de nettoyage](../../CLEANUP_REPORT.md).

## Périmètre et décision

Candidat autonome issu de `44914f5`. Référence WildFly v7 conservée à `950339e`. La recette porte sur les sept modules et les six lignes auparavant PARTIAL. Le runtime et les migrations sont ceux du candidat autonome. Les compléments apportés au dépôt portent sur les tests et la documentation.

Le sujet demande quatre profils, l’interface des modules 1 à 7, les règles RG1 à RG48, des tâches planifiées, les PDF et les e-mails, un jeu fictif, les sources, un README et un rapport technique détaillé incluant D1 à D5. La section Technologies recommandées cite Spring Boot 3, Java 17 ou plus, React ou Angular, MySQL ou PostgreSQL et Maven ou Gradle. Elle cite OpenPDF, iText ou JasperReports parmi les recommandations pour les PDF. PDFBox est l’écart retenu à cette recommandation. Les documents générés ont été vérifiés. Les sections Développement et Livrables obligatoires n’imposent aucun serveur Jakarta EE externe. Le JAR Tomcat répond au format backend Spring Boot demandé.

## Validation technique

| Contrôle | Statut et preuve |
|---|---|
| Build Windows et JAR | PASS. `mvnw.cmd -o -B -ntp clean verify` avec cache Maven et cache npm locaux. 27 tests Java isolés réussis. Le JAR embarque React et les migrations Flyway. |
| Frontend | PASS. `npm.cmd --prefix frontend run lint` et `npm.cmd --prefix frontend test`. Trois tests Vitest. |
| MySQL 26.10.0 | PASS pour 33 cas distincts. `mvnw.cmd -Pmysql-integration test-compile failsafe:integration-test failsafe:verify` a validé 32 cas sur la base vierge. Le seul échec concernait la lecture JDBC du test RG46 avant le flush JPA. Après correction, le même cycle avec `-Dit.test=ConventionIntegrationTest#academicNumericParametersArePersistedAndEditableByTheCoordinator` a réussi. Le premier essai sur une base de test réutilisée avait également échoué sur la première page du journal saturée par l’historique. Le test d’audit a réussi sur base vierge. |
| Installation Docker Compose | PASS. `docker compose -p stageensa-academic --profile demo up --build -d --wait` avec le fichier d’environnement local. Les trois conteneurs sont sains sur une installation neuve. Actuator renvoie UP, Mailpit renvoie HTTP 200. La [recette de migration](ARCHITECTURE_MIGRATION_REPORT.md) conserve la preuve de persistance après recréation. |
| Quatre rôles, export et téléchargement | PASS. `node scripts/verify-stageensa-ui.cjs` sous Edge sur la copie autonome. Connexion et tableaux des quatre rôles, trois largeurs, menu clavier, CV envoyé et retéléchargé, exports coordinateur. Le jeu vérifié contient 46 étudiants, 11 entreprises, 39 offres et 78 candidatures. |
| Sauvegardes et historique | PASS. Copie dédiée de l’instantané autonome avec répertoire PDF. Les notes de 14,40 et 14,80/20 sont présentes pour deux versions chacune. La preuve antérieure couvre les 173 empreintes et le redémarrage. |
| SMTP | PASS. Le rejeu réel après refus temporaire, la persistance de la tentative et Mailpit sont documentés dans la [recette de migration](ARCHITECTURE_MIGRATION_REPORT.md). Actualisation des preuves événementielles avec la suite MySQL. |

SHA-256 du JAR de cette recette `D2AC38B8D7BC8524AE269742782662DAC70F48753488EB7A87283AFEE9A9D7DF`. Les journaux locaux associés aux commandes de cette recette sont sous `.phase03-local/migration-audit/academic-*.log`. Les identifiants, sauvegardes et PDF privés restent hors des fichiers versionnés. Les tests ont utilisé des bases dédiées et une copie distincte des documents.

## Conformité fonctionnelle

**84 PASS** couvrent les 36 fonctionnalités et 48 règles de gestion. Les six exigences auparavant PARTIAL sont closes dans la matrice fonctionnelle. Les livrables documentaires obligatoires font l’objet du verdict de livraison.

| Exigence | Preuve académique et régression |
|---|---|
| RG6 | Tests de compte et de profil, accès direct aux pièces par identifiant tiers, refus de l’entreprise non propriétaire, du coordinateur d’une autre filière et de l’enseignant hors encadrement ou jury. Les CSV ont été contrôlés par comparaison SQL sur deux filières. |
| RG48 | Lecture après clôture, refus des mutations métier sur les ressources archivées, maintien des exports. Courses MySQL de clôture avec expiration, alertes de signature, rappels et correction de note. Protections métier au niveau des services de recrutement, conventions, suivi et soutenance. |
| RG46 | Vérification des paramètres persistés et modifiables pour les durées, plafonds, délais, taille du rapport final, durée de créneau et pondérations complémentaires. Les tests existants vérifient bornes, lectures métier et seuils de mention historiques. Le jury de trois enseignants et la notation sur vingt sont les contraintes structurelles explicites de RG39 et RG41. |
| F6.3 | Deux transactions sur MySQL. Premier cas avec deux salles et un jury commun. Second cas avec deux jurys distincts et une salle commune. Un seul créneau concurrent accepté dans chaque cas. Le test PFE conserve le contrôle des créneaux adjacents. |
| F7.1 et RG44 | Les assertions ciblent les deux canaux et les destinataires de l’offre validée (entreprise), de l’entretien et de l’acceptation (étudiant), de la convention validée (étudiant et entreprise), de l’alerte de signature (coordinateur), du retard de rapport (étudiant et encadrant) et de la planification (étudiant et jurés). Les parcours vérifient aussi les PV versionnés et leurs avis. |

Le parcours de stage d’été et celui de PFE sont vérifiés avec les tests MySQL `fullLifecycleSignedPdfReportsCommentsAndEvaluation` et `pfeReportSchedulingNotesAndVersionedCorrection`. Le PFE couvre la note initiale, la demande motivée, la correction et l’intégrité du PV d’origine. Les parcours HTTP historiques restent décrits dans le [rapport RC1](PHASE_06_01_REPORT.md). La [matrice](../design/REQUIREMENTS_TRACEABILITY.md) consigne les résultats par exigence.

## Robustesse avancée

Les essais à deux instances, les matrices exhaustives d’appels HTTP et l’injection de courses sur chaque mutation restent des compléments de robustesse. La concurrence réelle sur les conflits de salle et de jury, le contrôle des périmètres et la lecture seule après archivage restent des critères académiques. Les preuves inter-instance de révocation et de clôture RG13 restent dans le [rapport v7](FINAL_RELEASE_REPORT.md). Une coupure entre l’acceptation SMTP et le commit peut produire un renvoi.

## Limites et validation humaine

**Livraison académique globale en attente.** Les diagrammes D1 à D5 et le rapport technique détaillé ne sont pas présents dans le dépôt inspecté. Rapprocher les livrables du binôme du plan imposé par le sujet. Les rapports de recette et les documents de conception constituent des preuves à annexer. Les modèles PDF portent toujours la mention de modèle provisoire. L’acceptation académique appartient au binôme et à l’évaluateur. Le [scénario de démonstration](../DEMO_SCENARIO.md) décrit la présentation du candidat.
