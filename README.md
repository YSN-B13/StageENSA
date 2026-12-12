# StageENSA

Plateforme web de gestion des stages et projets de fin d'études (PFE) — ENSA Khouribga, filière IID.

## Prérequis techniques validés

- **Java :** Oracle JDK `25.0.5` (`javac 25.0.5`)
- **Build backend :** Apache Ant `1.10.17` (sans Maven ni Gradle ; wrapper portable `scripts/antw.cmd`)
- **Serveur d'application :** WildFly `41.0.1.Final`
- **Base de données :** MySQL Community Server `26.10.0` + pilote `mysql-connector-j:26.10.0`
- **Frontend (à initialiser en Phase 2) :** Node.js `v22.23.3`, npm `10.9.9` (`npm.cmd` sous Windows)

## Installation et reconstruction des dépendances Java

1. Reconstruire et vérifier les 68 bibliothèques locales (alignées sur `spring-boot-dependencies:3.5.16`) :

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/fetch-dependencies.ps1
```

2. Vérifier uniquement les empreintes SHA-1 et SHA-256 sans téléchargement :

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File scripts/fetch-dependencies.ps1 -VerifyOnly
```

## Configuration locale (hors Git, hors WAR)

1. Copier `build.properties.example` vers `build.properties` (non versionné) et ajuster `wildfly.home`.
2. Initialiser la base MySQL `stageensa_dev` avec `database/init-dev.sql` (exécuté par un administrateur MySQL).
3. Choisir le mode d'exécution :
   - **Profil `smoke` (par défaut) :** utilise `java:jboss/datasources/ExampleDS` de WildFly pour les vérifications techniques isolées.
   - **Profil `mysql` (développement) :** requiert MySQL `stageensa_dev` (aucun repli silencieux vers H2/ExampleDS). Configurer via variables d'environnement ou fichier externe :
     - Variables : `SPRING_PROFILES_ACTIVE=mysql`, `STAGEENSA_DB_URL`, `STAGEENSA_DB_USER`, `STAGEENSA_DB_PASSWORD`.
     - Ou copier `config/stageensa-local.properties.example` vers `config/stageensa-local.properties` (non versionné) et définir `STAGEENSA_CONFIG_FILE`.

## Compilation, tests et déploiement

Utiliser le wrapper portable `scripts\antw.cmd` (auto-détecte `JAVA_HOME` et Ant sans modifier la configuration globale du système) :

```cmd
scripts\antw.cmd verify
```

Cibles Ant disponibles :
- `clean` : supprime `build/` et `dist/`.
- `verify-deps` : contrôle les empreintes des JAR dans `lib/`.
- `compile` : compile les sources Java 25 (exclut `application-local.properties`).
- `test` : exécute les tests JUnit 5 (`build/test-reports/`).
- `war` : génère `dist/stageensa.war` (sans JAR `provided` ni `test`).
- `deploy` : copie `dist/stageensa.war` vers `${wildfly.home}/standalone/deployments`.
- `verify` : exécute `clean`, `verify-deps`, `test`, `war`.

## Documentation

- Vision produit : [PRODUCT_VISION.md](PRODUCT_VISION.md)
- Spécifications et règles métier : [PRD.md](PRD.md)
- Décision d'architecture : [docs/adr/ADR-001-architecture-and-build.md](docs/adr/ADR-001-architecture-and-build.md)
- Rapports de phase : `docs/reports/`
