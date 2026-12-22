# Phase 01 — Conception technique et formalisation des contrats métier

## 1. Résumé exécutif

La **Phase 1** a formalisé l'ensemble des contrats techniques et métier de StageENSA avant tout développement applicatif :
- Traçabilité exhaustive des **7 modules**, **36 fonctionnalités (`F1.1`–`F7.5`)** et **48 règles de gestion (`RG1`–`RG48`)**.
- Analyse des **14 questions ouvertes (`Q1`–`Q14`)** : `Q2` est résolue (`RESOLVED`), `Q10`–`Q13` sont proposées (`PROPOSED`), et `Q1`, `Q3`–`Q9`, `Q14` nécessitent une validation humaine (`NEEDS_APPROVAL`).
- Modèle logique MySQL `26.10.0` (`InnoDB`, 31 tables), 3 machines à états, contrats API REST `/api/v1`, architecture en monolithe modulaire, modèle de sécurité RBAC/ressources, stratégie de tests, backlog technique (dont les 15 avis OSV.dev détaillés) et plan découpé de la Phase 2.
- Toute la conception reste **provisoire** jusqu'à réception et réconciliation avec les diagrammes UML d'Aya (`D1`–`D5`). Aucune table métier ni aucun code métier n'a été créé.

## 2. Documents créés ou modifiés

- `docs/design/REQUIREMENTS_TRACEABILITY.md` : couverture des 7 modules, 36 fonctionnalités et 48 règles de gestion.
- `docs/design/BUSINESS_DECISIONS.md` : analyse et statut de `Q1` à `Q14`.
- `docs/design/DATABASE_DESIGN.md` : 31 entités logiques MySQL, contraintes, index et stratégie de verrouillage concurrent.
- `docs/design/STATE_MACHINES.md` : cycles de vie `Offre`, `Candidature`, `Convention` et tables de transitions JUnit.
- `docs/design/API_CONTRACT.md` : contrats REST `/api/v1` pour les 7 modules (aucun `GET` mutant).
- `docs/design/SOFTWARE_ARCHITECTURE.md` : monolithe modulaire par domaine métier et frontières transactionnelles.
- `docs/design/SECURITY_MODEL.md` : matrice des permissions, session HTTP/CSRF, anti-IDOR, upload PDF sécurisé, archivage `RG48`.
- `docs/design/TEST_STRATEGY.md` : pyramide de tests, correspondance `T-RG01`..`T-RG48` et jeu de données démo (`>= 30` étudiants, `>= 10` entreprises, `>= 25` offres, `>= 60` candidatures).
- `docs/planning/TECHNICAL_BACKLOG.md` : analyse des 15 avis OSV.dev et dette de prototypage (`TECH-01`..`TECH-04`).
- `docs/planning/PHASE_02_PLAN.md` : découpage de la Phase 2 en 10 tâches (`P2.1`–`P2.10`).
- `docs/reports/PHASE_01_REPORT.md` : présent rapport.

## 3. Architecture technique proposée

Monolithe modulaire Spring Boot `3.5.16` (WAR sur WildFly `41.0.1.Final`, JDK `25.0.5`, MySQL `26.10.0`, `JpaTransactionManager` via `spring.jta.enabled=false`) organisé en 13 packages domaine/transverses (`common`, `security`, `parameters`, `referentials`, `audit`, `notifications`, `accounts`, `offers`, `applications`, `conventions`, `supervision`, `defenses`, `dashboard`). Frontend React + TypeScript via `npm.cmd`, authentification par session HTTP (`JSESSIONID` `HttpOnly` + CSRF) et pattern Outbox pour les notifications e-mail (`RG44`).

## 4. Modèle de données logique

31 tables `InnoDB` (`utf8mb4_unicode_ci`) détaillées dans `docs/design/DATABASE_DESIGN.md`, incluant les tables d'association M:N (`etudiant_competence`, `offre_filiere`, `offre_competence`), les contraintes `UNIQUE` et `CHECK` MySQL, l'historique immuable (`historique_validation`, `commentaire_rapport`) et une stratégie de verrouillage pessimiste (`SELECT ... FOR UPDATE` dans un ordre déterministe) pour les 6 scénarios concurrents critiques (`RG15`, `RG17`, `RG20`, `RG22`–`RG24`, `RG32`, `RG40`).

## 5. Couverture des fonctionnalités et règles métier

- **Fonctionnalités :** 36/36 (`F1.1`–`F7.5`) rattachées aux modules et aux endpoints `/api/v1`.
- **Règles de gestion :** 48/48 (`RG1`–`RG48`) spécifiées dans `REQUIREMENTS_TRACEABILITY.md` avec préconditions, contraintes, erreurs, cas limites et tests `T-RG01`..`T-RG48` envisagés.

## 6. Décisions résolues

- **Q2 (`RESOLVED`) :** Versions réelles confirmées en Phase 0/0.1 : MySQL Community Server `26.10.0`, `mysql-connector-j:26.10.0`, Apache Ant `1.10.17` (pool Eclipse `.p2`, wrapper `scripts/antw.cmd`).

## 7. Questions nécessitant une validation humaine

1. **Q1 (`NEEDS_APPROVAL`) :** Confirmation académique de l'utilisation d'Ant `1.10.17` (sans Maven/Gradle) et de WildFly `41.0.1.Final`.
2. **Q3 (`NEEDS_APPROVAL`) :** Ajout des états `CONFIRMEE`/`EXPIREE` dans `StatutCandidature`, point de départ du délai de 7 jours (`RG22`) et portée de l'annulation automatique (`F3.6` vs `RG23`).
3. **Q4 (`NEEDS_APPROVAL`) :** Décompte des places d'une offre (`ACCEPTEE + CONFIRMEE`).
4. **Q5 (`NEEDS_APPROVAL`) :** Validation des offres multi-filières par le coordinateur.
5. **Q6 (`NEEDS_APPROVAL`) :** Retour `REFUSEE -> BROUILLON`, annulation avant signature et gestion des avenants (`Convention`).
6. **Q7 (`NEEDS_APPROVAL`) :** Dépôt de la convention signée et moment obligatoire de l'affectation de l'encadrant (`RG31`).
7. **Q8 (`NEEDS_APPROVAL`) :** Accès des membres du jury non encadrants (`RG6`) et mode d'habilitation du tuteur entreprise (sans 5e rôle).
8. **Q9 (`NEEDS_APPROVAL`) :** Grille d'évaluation tuteur et règle d'arrondi des notes (`RG36`, `RG41`, `RG42`).
9. **Q14 (`NEEDS_APPROVAL`) :** Périmètre des diagrammes UML (`D1`–`D5` vs `D1`–`D7`).
10. **Décision sécurité dépendances (`TECHNICAL_BACKLOG.md`) :** Accord pour mettre à niveau Jackson (`2.21.4` → `2.21.7`) en début de Phase 2 afin de corriger 11 avis `HIGH`/`MODERATE` OSV.dev.

## 8. Risques techniques et métier

- **Risques techniques :** 5 avis `HIGH` sur `jackson-core` / `jackson-databind` (`2.21.4`, corrigés en `2.21.7`) ; 2 avis `CRITICAL` sur `spring-webmvc:6.2.19` non applicables (SSE fragments et `XsltView` inutilisés) ; sonde `GET` mutante (`TECH-01`) à retirer dès l'ouverture de la Phase 2.
- **Risques métier :** Ambiguïtés `Q3`–`Q9` non arbitrées pouvant impacter le schéma SQL et les machines à états si le développement démarre avant décision ; absence des diagrammes UML d'Aya à ce stade.

## 9. Résultats réels des vérifications

- `scripts\antw.cmd verify` : **PASS** (`68/68` dépendances vérifiées, `2/2` tests JUnit 5 `PrototypeSmokeTest` réussis, `dist/stageensa.war` généré).
- `https://api.osv.dev/v1/vulns/<id>` : 15 avis récupérés et analysés factuellement dans `TECHNICAL_BACKLOG.md`.
- `git status --short` : uniquement les nouveaux fichiers documentaires ajoutés, aucun code métier, aucune table MySQL créée, aucun secret ni binaire suivi.

## 10. État de préparation de la Phase 2

Le plan détaillé de la Phase 2 (`docs/planning/PHASE_02_PLAN.md`, tâches `P2.1`–`P2.10`) est prêt. Son démarrage reste bloqué par : (1) la validation humaine de la Phase 1, (2) la réconciliation UML avec le travail d'Aya, et (3) l'arbitrage des questions `Q1`, `Q8`, `Q13` et du patch `Jackson 2.21.7`.

## 11. Éléments restant à réconcilier avec les diagrammes UML

Dès réception des diagrammes `D1`–`D5` d'Aya, exécuter la procédure de réconciliation suivante sans modifier ses fichiers UML :
1. **Entités & Attributs (`D2` vs `DATABASE_DESIGN.md`) :** vérifier noms des classes/tables, types, champs obligatoires et enums.
2. **Associations & Cardinalités (`D2` vs `DATABASE_DESIGN.md`) :** comparer `1:1`, `1:N`, `M:N` et tables de jointure (`offre_filiere`, `tuteur`, `membre_jury`).
3. **États & Transitions (`D5` vs `STATE_MACHINES.md`) :** aligner les statuts `Offre`, `Candidature` (`CONFIRMEE`/`EXPIREE`), `Convention` (`REFUSEE`/`ANNULEE`).
4. **Responsabilités & Séquences (`D2`/`D3`/`D4` vs `SOFTWARE_ARCHITECTURE.md`/`API_CONTRACT.md`) :** vérifier l'attribution des méthodes métier (`postuler`, `accepter`, `confirmer`, `valider`, `planifier`) et l'ordre des appels S1/S2/S3.
5. **Acteurs & Permissions (`D1` vs `SECURITY_MODEL.md`) :** confirmer les cas d'utilisation des 4 rôles et de l'acteur technique `SYSTEME`.

## 12. Tableau des critères de sortie (Phase 1)

| Critère de sortie | Statut | Détails |
|---|---|---|
| Traçabilité 7 modules, 36 F, 48 RG | **PASS** | `docs/design/REQUIREMENTS_TRACEABILITY.md` |
| Analyse Q1–Q14 | **PASS** | `docs/design/BUSINESS_DECISIONS.md` (`Q2` résolue, `Q1`/`Q3`–`Q9`/`Q14` en attente d'approbation) |
| Modèle logique MySQL & concurrence | **PASS** | `docs/design/DATABASE_DESIGN.md` |
| Machines à états | **PASS** | `docs/design/STATE_MACHINES.md` |
| Contrats API REST `/api/v1` | **PASS** | `docs/design/API_CONTRACT.md` |
| Architecture applicative & sécurité | **PASS** | `docs/design/SOFTWARE_ARCHITECTURE.md`, `docs/design/SECURITY_MODEL.md` |
| Stratégie de tests, backlog OSV & plan Phase 2 | **PASS** | `TEST_STRATEGY.md`, `TECHNICAL_BACKLOG.md`, `PHASE_02_PLAN.md` |
| Build existant (`scripts\antw.cmd verify`) | **PASS** | Compilation, 2/2 tests JUnit 5, WAR OK |
| Réconciliation UML avec Aya | **PENDING** | En attente des diagrammes UML d'Aya |
| Arbitrage humain Q1, Q3–Q9, Q14 | **PENDING** | En attente de validation humaine |

**Statut global de la Phase 1 :** **PASS (conception technique provisoire prête ; en attente de validation humaine et de réconciliation UML avant Phase 2)**.
