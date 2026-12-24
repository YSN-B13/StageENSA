# Plan de la Phase 2 — Socle applicatif, DB, comptes et sécurité (Provisoire)

> **Prérequis d'entrée :** Validation humaine de la Phase 1, réconciliation avec les diagrammes UML d'Aya (`D1`–`D5`), arbitrage des questions bloquantes (`Q1`, `Q8`, `Q13`), et décision sur la mise à jour patch `Jackson 2.21.7`.  
> **Périmètre :** Module 1 (`F1.1`–`F1.7`), règles `RG1`–`RG6`, `RG44`–`RG46`, `RG48` (socle), initialisation frontend React + TypeScript.

## Découpage en tâches indépendantes

| Tâche | Description | Dépendances | Critères d'acceptation & Tests |
|---|---|---|---|
| **P2.1 — Nettoyage prototype & Jackson** | Supprimer `HealthProbeEntity` / `verifyTx` (`TECH-01`..`03`), `DROP TABLE phase0_health_probe`, appliquer patch `Jackson 2.21.7` si approuvé. | Accord backlog technique | `scripts\antw.cmd verify` PASS ; `GET /api/v1/health` en lecture seule. |
| **P2.2 — Schéma SQL initial & Seed** | Scripts SQL versionnés (`database/schema-v1.sql`) pour référentiels (`filiere`, `annee_universitaire`, `salle`, `competence`, `parametre_config`, `compte`, `etudiant`, `entreprise`, `enseignant`, `coordinateur`, `historique_validation`, `notification`). | Réconciliation `D2` | Exécution propre sur `stageensa_dev` ; seed initial coordinateur (`Q13`). |
| **P2.3 — Couche `common`, `parameters`, `referentials`, `audit`** | Exceptions structurées, `@RestControllerAdvice`, `ClockProvider`, lecture `parametre_config`, garde `AnneeUniversitaire.cloturee`. | P2.2 | Tests unitaires erreurs JSON et `RG46`/`RG48`. |
| **P2.4 — Comptes, rôles et BCrypt (`RG1`, `RG2`, `RG4`)** | Entités + repositories + services inscription étudiant (`F1.1`) et entreprise (`F1.2`), création enseignant par coordinateur (`F1.3`). | P2.2, P2.3 | `T-RG01`, `T-RG02`, `T-RG04` (doublons email/numéro, BCrypt, rôle unique). |
| **P2.5 — Authentification & Sécurité (`F1.4`, `RG5`, `RG6`)** | `SecurityConfig` (session HttpOnly, CSRF `CookieCsrfTokenRepository`, `SessionRegistry` pour invalidation sur désactivation), `AccessControlService`. | P2.4 | Tests API : anonyme `401`, rôle interdit `403`, compte désactivé bloqué (`T-RG05`). |
| **P2.6 — Validation entreprises & activation (`F1.6`, `F1.7`, `RG3`, `RG45`)** | Endpoints `approve`, `reject`, `activate`, `deactivate` avec historisation `RG45` et notification `RG44`. | P2.5 | `T-RG03`, `T-RG05`, `T-RG45`. |
| **P2.7 — Profils et dépôt CV PDF (`F1.5`, `NFR-02`)** | Mise à jour profil propre, upload CV PDF sécurisé (signature `%PDF-`, taille max, UUID, hors webroot), téléchargement autorisé. | P2.5 | `T-RG06` (IDOR bloqué), rejet fichier non-PDF et traversée de chemin. |
| **P2.8 — Initialisation Frontend React + TypeScript** | `frontend/` via `npm.cmd` (Vite + React + TS + lockfile), proxy dev `/api/v1`, client API typé, gestion session/CSRF. | P2.5 | `npm.cmd run build` et lint/typecheck PASS. |
| **P2.9 — Écrans Connexion, Inscriptions & Gestion comptes** | Pages publiques (Login, Inscription étudiant/entreprise), Profil + CV, Tableau coordinateur (validation entreprises, création enseignants, activation). | P2.6, P2.7, P2.8 | Tests navigateur des parcours M1 (`F1.1`–`F1.7`). |
| **P2.10 — Recette Phase 2 & Rapport** | Exécution `antw.cmd verify`, tests d'intégration MySQL + WildFly, rapport `PHASE_02_REPORT.md`. | P2.1–P2.9 | 100 % des critères `F1.1`–`F1.7` et `RG1`–`RG6` PASS. |
