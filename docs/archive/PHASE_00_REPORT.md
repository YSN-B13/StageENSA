# Phase 00 — Configuration et validation de l'environnement technique

## Objectif et périmètre autorisé

- **Périmètre autorisé :** Phase 0 uniquement — inventaire réel de l'environnement, vérification des outils (JDK, Ant, WildFly, MySQL, Node/npm, Eclipse), gestion locale des dépendances Java sans Maven, adaptation PStack (`.agents/skills/stageensa-engineering/SKILL.md`), prototype minimal Spring Boot 3.5 + Ant + Java 25 + WildFly WAR, ADR-001 et rapport `docs/reports/PHASE_00_REPORT.md`.
- **Hors périmètre :** Aucune fonctionnalité métier (`F1.1`–`F7.5`), aucune implémentation des règles `RG1`–`RG48`, aucune autre phase sans validation humaine explicite.

## État initial réellement constaté

Au démarrage, le dépôt `c:\Users\user\Documents\StageENSA` contenait uniquement 4 fichiers et n'était pas initialisé en dépôt Git (`fatal: not a git repository`) :
- `AGENTS.md`
- `PRD.md`
- `PRODUCT_VISION.md`
- `Projet_JEE_StageENSA.pdf`

Inventaire système constaté sur la machine Windows :
- **Java / JDK :** `java version "25.0.5" 2026-10-20 LTS`, `javac 25.0.5` (`C:\Program Files\Common Files\Oracle\Java\javapath\java.exe`, `C:\Program Files\Java\jdk-25.0.5`). `JAVA_HOME` n'était pas défini dans l'environnement par défaut.
- **Apache Ant :** Absent du `PATH` (`where.exe ant` vide). Aucun Ant 1.9 installé. Eclipse 2026-09 embarque `Apache Ant(TM) version 1.10.17 compiled on April 6 2026` dans `C:\Users\user\.p2\pool\plugins\org.apache.ant_1.10.17.v20260410-1000\bin\ant.bat`.
- **Eclipse :** `C:\Users\user\eclipse\jee-2026-09\eclipse\` (`4.41.0.20260903-0719`), configuré dans `eclipse.ini` avec `-vm C:/Users/user/.p2/pool/plugins/org.eclipse.justj.openjdk.hotspot.jre.full.win32.x86_64_25.0.4.v20260826-0822/jre/bin`.
- **WildFly :** `C:\Users\user\Downloads\wildfly-41.0.1.Final\wildfly-41.0.1.Final` (`WildFly 41.0.1.Final (WildFly Core 33.0.1.Final)`), contenant déjà des déploiements tiers (`ejbtest.war`, `TP7.war`, `TP7_Colle.war`, `mysql-connector-j-26.10.0.jar`) qui n'ont pas été modifiés.
- **MySQL :** `C:\Program Files\MySQL\MySQL Server 26.10\bin\mysql.exe Ver 26.10.0 for Win64 on x86_64 (MySQL Community Server - GPL)`, service Windows `MySQL2610` en état `Running` (`Automatic`), port `3306` en écoute. Pilote `C:\Users\user\Downloads\mysql-connector-j-26.10.0.jar` présent.
- **Node.js / npm :** `node -v` → `v22.23.3` ; `npm.cmd -v` → `10.9.9` (`npm.ps1` et `profile.ps1` bloqués par la politique d'exécution PowerShell).

## Travaux réalisés et fichiers modifiés

- `.gitignore` : exclusion des binaires téléchargés (`lib/**/*.jar`), répertoires `build/`, `dist/`, `frontend/node_modules/`, `build.properties`, `application-local.properties`.
- `build.properties.example` : modèle de configuration locale (`wildfly.home`, `java.source=25`, `java.target=25`).
- `dependencies.lock.tsv` : manifeste de 68 artefacts Java alignés sur le BOM `org.springframework.boot:spring-boot-dependencies:3.5.16` (scopes `compile`, `provided`, `runtime`, `test`), avec URL Maven Central exacte, `published_sha1`, `sha256` calculé, licence et justification.
- `scripts/fetch-dependencies.ps1` : reconstruction et vérification stricte (`-VerifyOnly`) des répertoires `lib/{compile,runtime,provided,test}` contre `dependencies.lock.tsv`.
- `build.xml` : cibles Ant `clean`, `verify-deps`, `compile`, `compile-tests`, `test`, `war`, `deploy`, `verify`.
- `.agents/skills/stageensa-engineering/SKILL.md` : adaptation du workflow PStack pour Antigravity avec mention de source et licence.
- `database/init-dev.sql` : script SQL de création de la base dédiée `stageensa_dev` (sans mot de passe en clair).
- Prototype Spring Boot 3.5.16 (WAR WildFly) :
  - `backend/src/main/java/ma/ensa/stageensa/StageEnsaApplication.java` (`SpringBootServletInitializer`, `@EnableScheduling`)
  - `backend/src/main/java/ma/ensa/stageensa/config/SecurityConfig.java` (`SecurityFilterChain`, `BCryptPasswordEncoder`)
  - `backend/src/main/java/ma/ensa/stageensa/health/HealthProbeEntity.java`
  - `backend/src/main/java/ma/ensa/stageensa/health/HealthProbeRepository.java`
  - `backend/src/main/java/ma/ensa/stageensa/health/HealthProbeService.java` (`@Transactional`, `@Scheduled`)
  - `backend/src/main/java/ma/ensa/stageensa/health/HealthController.java` (`GET /api/v1/health`)
  - `backend/src/main/resources/application.properties` (DataSource JNDI `java:jboss/datasources/ExampleDS` par défaut pour smoke test sans altérer les bases existantes, surcharge optionnelle par `application-local.properties`)
  - `backend/src/main/resources/application-mysql.properties.example`
  - `backend/src/main/webapp/WEB-INF/jboss-deployment-structure.xml`
  - `backend/src/test/java/ma/ensa/stageensa/PrototypeSmokeTest.java`
- `docs/adr/ADR-001-architecture-and-build.md` : décision d'architecture et résolution des conflits WildFly 41.

## Décisions techniques (ADR) et hypothèses

- **ADR-001 :** Conservation de Spring Boot `3.5.16` + React/TypeScript + MySQL `26.10.0`, assemblés par Apache Ant `1.10.17` (sans Maven ni Gradle) et déployés en WAR sur WildFly `41.0.1.Final` avec JDK `25.0.5`.
- **Résolution des conflits WildFly 41 / Spring Boot 3.5 :**
  1. Conflit `slf4j-jboss-logmanager` vs `Logback` → résolu par exclusion du sous-système `logging` dans `jboss-deployment-structure.xml`.
  2. Conflit `jakarta.persistence-api` 3.2 (WildFly) vs Hibernate 6.6 / JPA 3.1 (Spring Boot) sur `SessionFactory.getSchemaManager()` → résolu par exclusion du sous-système `jpa` et des modules `jakarta.persistence.api` et `org.hibernate` dans `jboss-deployment-structure.xml`.
- **Hypothèse :** Les bibliothèques optionnelles des phases suivantes (OpenPDF, Spring Mail / Angus Mail, Mockito, etc.) seront ajoutées à `dependencies.lock.tsv` au début des phases concernées après vérification de compatibilité Java 25.

## Dépendances / versions / checksums (si concernés)

- Manifeste complet dans `dependencies.lock.tsv` (68 entrées : 61 `compile`, 1 `provided`, 2 `runtime`, 4 `test`).
- Tous les hashes `SHA-1` publiés sur `https://repo.maven.apache.org/maven2/` et `SHA-256` calculés localement ont été vérifiés par `scripts/fetch-dependencies.ps1 -VerifyOnly` (68/68 OK).
- Inspection de `dist/stageensa.war` via `jar tf` : `63` JAR dans `WEB-INF/lib`, `0` JAR `test` ou `provided` embarqué.

## Traçabilité F / RG / UML / implémentation / tests

- Phase 0 technique uniquement : aucune fonctionnalité `F1.1`–`F7.5` ni règle `RG1`–`RG48` implémentée (conformément à la porte de sortie).
- `BCryptPasswordEncoder` vérifié par `PrototypeSmokeTest.bcryptPasswordEncoderWorksOnJava25()` (prérequis technique pour `RG1`).

## Commandes exécutées et résultats

| Commande / Action | Résultat | Détails observés |
|---|---|---|
| `java -version` / `javac -version` | **PASS** | `25.0.5` |
| `ant.bat -version` (pool Eclipse `.p2`) | **PASS** | `Apache Ant(TM) version 1.10.17` (`ant` absent du `PATH`) |
| `mysql.exe --version` | **PASS** | `Ver 26.10.0 for Win64 on x86_64` |
| `mysql.exe -u root -e "SELECT VERSION(), @@version_comment;"` | **BLOQUÉ** | `ERROR 1045 (28000): Access denied for user 'root'@'localhost' (using password: NO)` |
| `node -v` / `npm.cmd -v` | **PASS** | `v22.23.3` / `10.9.9` (`npm.ps1` bloqué par ExecutionPolicy) |
| `ant.bat verify` (`verify-deps`, `compile`, `test`, `war`) | **PASS** | 68/68 deps OK ; 2/2 tests JUnit 5 réussis ; `dist/stageensa.war` généré |
| Déploiement `stageensa.war` sur WildFly 41.0.1.Final | **PASS** | `stageensa.war.deployed` créé après ajout de `jboss-deployment-structure.xml` |
| `GET http://127.0.0.1:8080/stageensa/api/v1/health` | **PASS** | HTTP `200` : `{"javaVersion":"25.0.5","status":"UP","scheduledTicks":1,"springBootVersion":"3.5.16","jpaProbeCount":1}` |
| `GET http://127.0.0.1:8080/stageensa/api/v1/secured` | **PASS** | HTTP `401` (sécurité active) |
| `jboss-cli.bat --connect command=:shutdown` | **PASS** | `{"outcome" => "success"}` (artefacts `stageensa.war*` nettoyés de `standalone/deployments`) |

## Revue du diff et vérifications de sécurité

- Aucun secret, mot de passe ou donnée réelle étudiante dans le dépôt.
- `application-local.properties` et `build.properties` sont exclus du suivi via `.gitignore` et ignorés lors du packaging `compile`/`war`.
- Aucune base de données existante (`db_commande`, `parc_info`) ni aucun déploiement existant sur WildFly n'a été altéré.
- Isolation des scopes vérifiée : aucun JAR de test (`junit`, `spring-test`, `h2`) ni `jakarta.servlet-api` présent dans `WEB-INF/lib`.

## Écarts, risques, blocages et travaux non réalisés

1. **Connexion MySQL réelle (`stageensa_dev`) — BLOQUÉ :** Le serveur MySQL `26.10.0` (`MySQL2610`) est actif sur le port `3306`, mais aucun identifiant de développement n'est disponible sans saisie humaine (`ERROR 1045` sans mot de passe). Le test JPA du prototype a donc validé Hibernate/Spring Data JPA sur `ExampleDS` (WildFly) en attendant l'initialisation de `stageensa_dev` via `database/init-dev.sql`.
2. **Ant 1.9 absent du PATH :** L'environnement dispose d'Ant `1.10.17` dans le pool Eclipse `.p2`, et non d'Ant `1.9`.
3. **Politique d'exécution PowerShell :** `profile.ps1` et `npm.ps1` sont bloqués par la stratégie Windows ; utiliser `npm.cmd` et `powershell -ExecutionPolicy Bypass` pour `scripts/fetch-dependencies.ps1`.
4. **Dépôt Git non initialisé :** `git init` n'a pas été exécuté automatiquement.

## Questions nécessitant une décision humaine

1. **Base de données MySQL :** Pouvez-vous exécuter `database/init-dev.sql` sur votre serveur MySQL `26.10.0` (création de `stageensa_dev` et utilisateur dédié), puis renseigner `backend/src/main/resources/application-local.properties` (non versionné) pour valider la sonde JPA sur MySQL réel ?
2. **Questions ouvertes Q1–Q14 du `PRD.md` :**
   - Confirmation académique (Q1) de l'usage d'Ant `1.10.17` sans Maven et du déploiement WildFly 41 (validé techniquement via `jboss-deployment-structure.xml`).
   - Arbitrage des questions métier Q3–Q14 avant la fin de la Phase 1 (conception UML).
3. **Initialisation Git :** Souhaitez-vous initialiser le dépôt Git local (`git init`) et effectuer un premier commit pour figer la Phase 0 ?

## Critères de sortie et statut de la phase

| Critère de sortie (PRD §12 / AGENTS.md §6) | Statut | Preuve |
|---|---|---|
| Inventaire réel de l'environnement | **PASS** | JDK 25.0.5, Ant 1.10.17, WildFly 41.0.1.Final, MySQL 26.10.0, Node 22.23.3 / npm 10.9.9 |
| Lockfile et script de vérification sans Maven | **PASS** | `dependencies.lock.tsv` (68 entrées), `scripts/fetch-dependencies.ps1` |
| Compilation et tests JUnit 5 via Ant | **PASS** | `ant verify` (`BUILD SUCCESSFUL`, 2/2 tests) |
| Prototype Spring Boot 3.5 WAR déployé sur WildFly 41 (MVC, Security, JPA, `@Scheduled`) | **PASS** | `GET /api/v1/health` -> `200`, `GET /api/v1/secured` -> `401` |
| Connexion MySQL réelle (`stageensa_dev`) | **BLOQUÉ** | En attente de création de la base `stageensa_dev` et identifiants locaux |
| Adaptation PStack et ADR-001 | **PASS** | `.agents/skills/stageensa-engineering/SKILL.md`, `docs/adr/ADR-001-architecture-and-build.md` |

**Statut global de la Phase 0 :** **PASS avec réserve (connexion MySQL `stageensa_dev` à activer par l'utilisateur)**.

## Proposition pour la phase suivante (sans exécution)

Sous réserve de votre validation de la Phase 0 :
- **Phase 1 — Conception et clarification des règles :** réalisation des diagrammes UML `D1`–`D5` (et sous-diagrammes), matrice de traçabilité `F` / `RG` et arbitrage des questions ouvertes `Q3`–`Q14` du `PRD.md` avant tout développement métier.
