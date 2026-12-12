# Phase 0.1 — Finalisation et validation définitive de l'environnement

## Résumé exécutif

La **Phase 0.1** a levé toutes les réserves de la Phase 0 :
- Exécution portable d'Apache Ant `1.10.17` via `scripts/antw.cmd` (sans dépendre d'un chemin fixe ni modifier le système).
- Séparation stricte des profils Spring Boot (`smoke` sur `ExampleDS` vs `mysql` sur `stageensa_dev` sans aucun repli silencieux vers H2) et chargement d'une configuration externe hors WAR (`STAGEENSA_CONFIG_FILE`).
- Validation complète sur **WildFly 41.0.1.Final + JDK 25.0.5 + MySQL 26.10.0 (`stageensa_dev`)** : connexion JDBC, CRUD JPA, commit et **rollback transactionnel** (corrigé via `spring.jta.enabled=false` pour forcer `JpaTransactionManager`), Spring Security (`401`), `@Scheduled`, redéploiement à chaud et persistance après redémarrage du serveur.
- Vérification des 68 dépendances (0 doublon, 15 avis OSV.dev documentés sur le BOM Spring Boot 3.5.16), initialisation du dépôt Git local sans aucun secret ni binaire, et mise à jour documentaire.

## Fichiers modifiés et créés

- `scripts/antw.cmd` : wrapper portable Apache Ant / JDK 25 (CRLF, ASCII).
- `build.properties.example`, `.gitignore`, `README.md` : documentation reproductible et exclusions Git (`config/stageensa-local.properties`, `lib/**/*.jar`, `build/`, `dist/`).
- `config/stageensa-local.properties.example` : modèle externe de configuration MySQL (hors Git, hors WAR).
- `backend/src/main/resources/application.properties` : profil par défaut `smoke`, import optionnel `STAGEENSA_CONFIG_FILE`, `spring.jta.enabled=false`.
- `backend/src/main/resources/application-smoke.properties` et `backend/src/main/resources/application-mysql.properties` (suppression de l'ancien `application-mysql.properties.example`).
- `backend/src/main/java/ma/ensa/stageensa/health/HealthProbeEntity.java`, `HealthProbeService.java`, `HealthController.java` : métadonnées JDBC, `SELECT 1`, cycle CRUD JPA complet et test de rollback transactionnel.
- `AGENTS.md`, `PRD.md`, `docs/adr/ADR-001-architecture-and-build.md` : mise à jour des versions réellement constatées et des résolutions techniques.
- `docs/reports/PHASE_00_01_REPORT.md` : présent rapport.

## Décisions techniques et vérifications PStack

1. **Isolation des transactions (`spring.jta.enabled=false`) :** Lors du premier essai sur WildFly 41 + MySQL, Spring Boot auto-configurait `JtaTransactionManager` (via JTA WildFly) avec un `HikariDataSource` non-XA, provoquant l'échec du rollback (`rollbackOk: false`, `countBeforeRollback: 1`, `countAfterRollback: 2`). L'ajout de `spring.jta.enabled=false` impose `JpaTransactionManager`, ce qui a validé le rollback JDBC/JPA (`rollbackOk: true`, `countBeforeRollback: 3`, `countAfterRollback: 3`).
2. **Séparation des profils :** En profil `mysql`, `STAGEENSA_DB_PASSWORD` est obligatoire et `hikari.initialization-fail-timeout=5000` garantit un échec explicite au démarrage si MySQL est inaccessible (aucun repli vers H2 ou `ExampleDS`).
3. **Vérification PStack :** Le skill `.agents/skills/stageensa-engineering/SKILL.md` est reconnu et listé nativement par Antigravity dans le catalogue des skills du workspace. Les mécanismes propres à Cursor (commandes slash Cursor, délégations de modèles propriétaires, Bugbot) restent exclus et remplacés par des contrôles explicites (`antw.cmd verify`, tests d'intégration WildFly/MySQL, revue manuelle du diff).

## Commandes exécutées et résultats réels des tests

| Vérification | Commande / Requête | Résultat | Preuve observée |
|---|---|---|---|
| Wrapper Ant portable | `.\scripts\antw.cmd -version` | **PASS** | `Apache Ant(TM) version 1.10.17 compiled on April 6 2026` |
| Build + deps + JUnit 5 | `.\scripts\antw.cmd verify` | **PASS** | `68/68` deps OK ; `2/2` tests JUnit 5 (`PrototypeSmokeTest`) ; `dist/stageensa.war` généré |
| Déploiement WildFly + MySQL | `standalone.bat` + `STAGEENSA_CONFIG_FILE` | **PASS** | `Boot1 Deployed: True` |
| JDBC / MySQL / CRUD / Rollback / `@Scheduled` | `GET /stageensa/api/v1/health?record=true&verifyTx=true` | **PASS** | HTTP `200`, `activeProfiles: ["mysql"]`, `databaseProductName: "MySQL"`, `databaseProductVersion: "26.10.0"`, `catalog: "stageensa_dev"`, `jdbcPingOk: true`, `createOk/readOk/updateOk/deleteOk/rollbackOk: true`, `scheduledTicks: 1` |
| Spring Security | `GET /stageensa/api/v1/secured` | **PASS** | HTTP `401` |
| Redéploiement à chaud | `jboss-cli.bat --connect "deploy --force ...\stageensa.war"` | **PASS** | HTTP `200` après redéploiement (`jpaProbeCount: 3`) |
| Persistance après redémarrage | Redémarrage complet WildFly + `GET /stageensa/api/v1/health` | **PASS** | HTTP `200`, `jpaProbeCount: 3` conservé dans `stageensa_dev` |
| Nettoyage WildFly | `jboss-cli.bat --connect "undeploy stageensa.war"` + `:shutdown` | **PASS** | `{"outcome" => "success"}` |

## Preuves de connexion à MySQL

Extrait réel de la réponse JSON retournée par WildFly 41 connecté à MySQL :
- `databaseProductName`: `"MySQL"`
- `databaseProductVersion`: `"26.10.0"`
- `driverName`: `"MySQL Connector/J"`
- `driverVersion`: `"mysql-connector-j-26.10.0 (Revision: fac9201148ebe3f84a5754cb86ebbacaf1cdce7f)"`
- `catalog`: `"stageensa_dev"`
- `jdbcPingOk`: `true`
- Utilisateur applicatif dédié : `stageensa_dev@localhost` (jamais `root`, aucun mot de passe en clair dans Git, les logs, les rapports ou le WAR).

## Vérification des dépendances

- **Intégrité :** `68/68` artefacts vérifiés (`SHA-1` publié Maven Central + `SHA-256` local).
- **Doublons :** `0` doublon dans `dependencies.lock.tsv`.
- **Séparation des scopes :** `63` JAR dans `WEB-INF/lib` (`61` `compile` + `2` `runtime`), `0` JAR `provided` (`jakarta.servlet-api`) ou `test` (`junit`, `spring-test`, `spring-boot-test`, `h2`) dans le WAR.
- **Vulnérabilités connues (OSV.dev `https://api.osv.dev/v1/querybatch`) :** `15` avis remontés sur les versions alignées du BOM `spring-boot-dependencies:3.5.16` (`spring-web:6.2.19`, `spring-webmvc:6.2.19`, `jackson-core:2.21.4`, `jackson-databind:2.21.4`, `log4j-api:2.24.3`). Aucune version n'a été modifiée unilatéralement afin de préserver l'alignement BOM Spring Boot 3.5.16 ; ces avis devront être suivis lors de la montée de version Spring Boot si une version `3.5.x` ultérieure est publiée.

## État du dépôt Git

- Dépôt local initialisé via `git init`.
- Contrôle `git status --short -uall` : aucun secret (`config/stageensa-local.properties`, `build.properties`), aucun JAR téléchargé (`lib/**/*.jar`), aucun WAR (`dist/`), aucun répertoire généré (`build/`) n'est suivi.
- Premier commit local créé sans dépôt distant ni push.

## Risques résiduels

- Avis de sécurité OSV.dev sur 5 artefacts du BOM Spring Boot `3.5.16` (à surveiller avant mise en production).
- La sonde technique `phase0_health_probe` créée dans `stageensa_dev` contient 3 lignes techniques de test (à purger lors de l'initialisation du schéma métier en Phase 2).

## Critères de sortie (Phase 0.1)

| Critère de sortie | Statut | Preuve |
|---|---|---|
| Build Ant (`scripts/antw.cmd verify`) | **PASS** | `BUILD SUCCESSFUL` |
| Tests unitaires (JUnit 5) | **PASS** | `2/2` tests réussis (`PrototypeSmokeTest`) |
| Tests d'intégration MySQL | **PASS** | `MySQL 26.10.0`, `stageensa_dev`, `SELECT 1` + CRUD OK |
| Déploiement WildFly | **PASS** | `stageensa.war` déployé, redéployé à chaud et désinstallé proprement |
| Transactions JPA sur MySQL (commit + rollback) | **PASS** | `createOk/readOk/updateOk/deleteOk/rollbackOk: true` |
| Sécurité minimale | **PASS** | `/api/v1/health` → `200`, `/api/v1/secured` → `401` |
| Persistance après redémarrage | **PASS** | `jpaProbeCount: 3` conservé après redémarrage WildFly |
| Reconstruction reproductible | **PASS** | `fetch-dependencies.ps1` + `antw.cmd verify` + `README.md` |
| Dépôt Git local initialisé et contrôlé | **PASS** | `git init` + commit local, 0 secret/binaire |
| Aucun secret exposé | **PASS** | `config/stageensa-local.properties` ignoré et hors WAR |

## Recommandation de passage à la phase suivante

L'environnement technique est **validé et prêt**. Je recommande de passer à la **Phase 1 — Conception UML et clarification des règles (`D1`–`D5`, matrice de traçabilité et arbitrage des questions `Q1`–`Q14` du `PRD.md`)**, sous réserve de votre autorisation explicite.
