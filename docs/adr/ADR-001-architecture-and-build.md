# ADR-001 — Architecture technique et système de build (Phase 0)

**Statut :** Validé techniquement sur prototype (en attente d'approbation utilisateur pour passage en Phase 1/2)  
**Date :** 2026-12-12  
**Contexte :** Projet académique StageENSA (ENSA Khouribga, filière IID).

## Contraintes normatives et environnement constaté

- **Sujet PDF :** Spring Boot 3, React ou Angular, MySQL ou PostgreSQL, Java 17+, JUnit 5.
- **Contrainte utilisateur (`AGENTS.md`) :** Interdiction stricte d'utiliser Maven (`mvn`, `mvnw`) ou Gradle sans accord ; gestion locale des JAR via manifeste `dependencies.lock.tsv` et script de vérification.
- **Environnement local constaté :**
  - JDK : Oracle JDK `25.0.5` (`javac 25.0.5`).
  - Ant : `1.10.17` fourni dans le pool Eclipse `.p2` (`org.apache.ant_1.10.17.v20260410-1000`), aucun Ant 1.9 sur le `PATH`.
  - IDE : Eclipse Enterprise Java and Web Developers `2026-09` (`4.41.0`).
  - Serveur : WildFly `41.0.1.Final` (démarre sur JDK 25.0.5).
  - Base de données : MySQL Community Server `26.10.0` (service `MySQL2610` actif sur port `3306`) et pilote `mysql-connector-j:26.10.0`.
  - Frontend : Node.js `v22.23.3`, npm `10.9.9` (`npm.cmd`, `npm.ps1` bloqué par ExecutionPolicy Windows).

## Décision technique

1. **Backend :** Monolithe modulaire Spring Boot `3.5.16` (Spring MVC, Spring Security 6.5.11, Spring Data JPA 3.5.13, Hibernate 6.6.53.Final, Bean Validation 8.0.3.Final) packagé en **WAR** via `SpringBootServletInitializer` pour déploiement sur **WildFly 41.0.1.Final**.
2. **Isolation WildFly 41 (`WEB-INF/jboss-deployment-structure.xml`) :**
   - Deux conflits ont été observés et résolus lors du prototype Phase 0 :
     1. Conflit de logging (`slf4j-jboss-logmanager` de WildFly vs `Logback` de Spring Boot) → résolu par `<exclude-subsystems><subsystem name="logging"/></exclude-subsystems>`.
     2. Conflit JPA (`jakarta.persistence-api` 3.2 de WildFly vs Hibernate 6.6 / JPA 3.1 de Spring Boot : `SchemaManager` incompatible sur `SessionFactory`) → résolu par `<subsystem name="jpa"/>` et exclusion des modules `jakarta.persistence.api` et `org.hibernate`.
     3. Conflit de gestionnaire de transactions (`JtaTransactionManager` auto-configuré via JTA WildFly ne gérant pas le `HikariDataSource` non-XA, provoquant l'absence de rollback JDBC) → résolu par `spring.jta.enabled=false` dans `application.properties` afin d'utiliser `JpaTransactionManager`.
3. **Build et dépendances :** Apache Ant `1.10.17` (`build.xml`) avec cibles `clean`, `verify-deps`, `compile`, `test`, `war`, `deploy`, `verify`. Les 68 JAR sont alignés sur le BOM `spring-boot-dependencies:3.5.16`, indexés dans `dependencies.lock.tsv` (URL, SHA-1 publié Maven Central, SHA-256 calculé, licence, justification) et vérifiés par `scripts/fetch-dependencies.ps1`.
4. **Séparation des scopes :** `lib/provided` (API Servlet 6.0) et `lib/test` (JUnit 5, Spring Test, H2) sont exclus de `WEB-INF/lib` (63 JAR embarqués, 0 JAR interdit).
5. **Frontend :** React + TypeScript via Node `22.23.3` / `npm.cmd` (à initialiser en Phase 2).

## Conséquences et vérifications

- **Preuves acquises (Phase 0.1) :** Déploiement WAR réussi sur WildFly 41.0.1.Final + JDK 25.0.5 avec connexion MySQL `26.10.0` (`stageensa_dev`), CRUD JPA, commit et rollback transactionnel (`JpaTransactionManager`), Spring Security (`401` sur route protégée), `@Scheduled`, redéploiement à chaud et persistance après redémarrage du serveur.
