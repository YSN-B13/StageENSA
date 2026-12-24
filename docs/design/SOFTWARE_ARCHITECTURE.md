# Architecture applicative — StageENSA

> **Style retenu :** Monolithe modulaire Spring Boot `3.5.16` avec Tomcat embarqué dans un JAR exécutable ([ADR-002](../adr/ADR-002-standalone-maven.md)), organisé par domaine métier sous `ma.ensa.stageensa`.
> Aucun microservice, Kafka ou Redis (complexité non justifiée pour le périmètre académique).

Le Maven Wrapper construit le JAR, y compris les ressources Vite servies à la même origine que `/api/v1`. HikariCP se connecte à MySQL. Flyway installe le schéma et Hibernate le valide. Docker Compose démarre l’application et MySQL avec des volumes distincts pour la base et les fichiers privés.

## 1. Structure modulaire (`backend/src/main/java/ma/ensa/stageensa/`)

| Package | Responsabilité | Dépendances autorisées |
|---|---|---|
| `common` | Exceptions métier (`BusinessException`, `ConflictException`, `ForbiddenException`), `ClockProvider` (horloge injectable `RG10`/`RG22`), gestionnaire d'erreurs `@RestControllerAdvice`, utilitaires stockage PDF sécurisé | Aucune dépendance domaine |
| `security` | `SecurityConfig`, `CustomUserDetailsService`, `AccessControlService` (vérification propriété/filière/jury), gestion session & CSRF | `accounts` (lecture `Compte`) |
| `parameters` | Lecture/validation `ParametreConfig` (`RG46`) | `common` |
| `referentials` | `Filiere`, `AnneeUniversitaire` (et garde lecture seule `RG48`), `Salle`, `Competence` | `common` |
| `audit` | `HistoriqueValidation` (`RG45`) | `common` |
| `notifications` | `Notification`, `NotificationOutbox`, service d'envoi asynchrone/planifié SMTP (`RG44`) | `common` |
| `accounts` | `Compte`, `Etudiant`, `Entreprise`, `Enseignant`, `Coordinateur`, `Tuteur`, inscription, validation entreprise, activation/désactivation | `common`, `referentials`, `audit`, `notifications` |
| `offers` | `Offre`, catalogue/filtres, cycle de vie, job clôture (`RG13`) | `common`, `accounts`, `referentials`, `parameters`, `audit`, `notifications` |
| `applications` | `Candidature`, `Entretien`, confirmation atomique, job expiration (`RG22`) | `common`, `accounts`, `offers`, `parameters`, `audit`, `notifications` |
| `conventions` | `Convention`, `AvenantConvention`, génération avec PDFBox (`RG30`), job alerte J-7 (`RG28`) | `common`, `accounts`, `applications`, `parameters`, `audit`, `notifications` |
| `supervision` | Affectation encadrant (`RG32`), `RapportAvancement`, `CommentaireRapport`, `EvaluationTuteur`, job retard 15j (`RG33`) | `common`, `accounts`, `conventions`, `parameters`, `notifications` |
| `defenses` | `RapportFinal`, `Soutenance`, `MembreJury`, calcul note/mention (`RG41`–`RG42`), PV, `DemandeCorrectionNote` | `common`, `accounts`, `referentials`, `conventions`, `supervision`, `parameters`, `audit`, `notifications` |
| `dashboard` | Agrégations SQL coordinateur (`RG47`), dashboard étudiant, export CSV (`F7.4`) | Lecture repositories des modules ci-dessus |

## 2. Responsabilités des couches

- **Contrôleurs (`*Controller`) :** Validation syntaxique (`@Valid` Bean Validation), extraction de l'utilisateur authentifié (`@AuthenticationPrincipal`), délégation au service, mappage vers DTO de réponse. Aucune logique métier ni accès direct aux repositories.
- **DTO (`*Request`, `*Response`) :** Records ou classes Java typés ; les entités JPA ne sont jamais exposées en JSON.
- **Services (`*Service`) :** Frontière transactionnelle (`@Transactional` avec `JpaTransactionManager` pour les transactions locales). Appliquent les règles `RG1`–`RG48`, les verrous pessimistes (`@Lock(PESSIMISTIC_WRITE)`), l'horloge injectable et les vérifications d'archivage (`RG48`).
- **Repositories (`*Repository`) :** Interfaces `JpaRepository` + requêtes JPQL/SQL paramétrées (agrégations dashboard, requêtes avec `FOR UPDATE`).
- **Validateurs / Composants transverses :** Vérification contenu PDF (`%PDF-`, taille max), contrôle `AnneeUniversitaire.cloturee`, calcul `BigDecimal` des notes.
- **Tâches planifiées (`@Scheduled`) :** `OfferClosureJob` (`RG13`), `AcceptanceExpirationJob` (`RG22`), `ConventionAlertJob` (`RG28`), `ProgressReportReminderJob` (`RG33`), `OutboxMailDispatcherJob` (`RG44`). Toutes idempotentes et testables via horloge injectable.

## 3. Frontières transactionnelles

- Chaque cas d'utilisation métier s'exécute dans **une transaction unique** (`READ_COMMITTED` + verrous pessimistes ciblés).
- **Exception notable (`RG44`) :** L'envoi SMTP réel s'exécute **hors transaction métier** via `notification_outbox` afin qu'une panne SMTP n'annule jamais une acceptation ou une validation.
