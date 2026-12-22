---
name: stageensa-engineering
description: Workflow d'ingénierie StageENSA adapté de PStack pour Codex (comprendre, analyser, planifier, implémenter en TDD, vérifier, prouver, documenter). À utiliser pour toute tâche non triviale du projet StageENSA.
---

# StageENSA Engineering Workflow (Adaptation PStack)

> **Attribution et licence :** Ce workflow adapte les principes de la méthode [PStack](https://github.com/cursor/plugins/tree/main/pstack) (Cursor plugin, licence MIT/dépôt source) pour OpenAI Codex dans le cadre du projet académique StageENSA. PStack est utilisé uniquement comme méthodologie de développement, sans dépendance runtime ni mécanismes spécifiques à Cursor (commandes slash Cursor, délégations de modèles propriétaires, Bugbot ou automations externes).

## Règles préalables

1. Lire dans l'ordre : `AGENTS.md`, `Projet_JEE_StageENSA.pdf`, `PRD.md`, `PRODUCT_VISION.md`, puis les ADR/UML/rapports existants.
2. Ne jamais dépasser la phase autorisée par l'utilisateur.
3. Aucune utilisation de Maven (`mvn`, `mvnw`) ou Gradle ; build backend via Apache Ant et manifeste `dependencies.lock.tsv`.
4. Aucune invention de règle métier pour les ambiguïtés Q1–Q14 : proposer des options argumentées et attendre validation.

## Les 7 étapes du workflow

### 1. Comprendre (`poteto-mode`)
- Reformuler l'objectif, le périmètre de la phase autorisée et les critères de sortie.
- Inspecter l'état réel du dépôt (`Get-ChildItem`, `git status` si initialisé) sans supposer l'existence de fichiers ou d'outils.

### 2. Analyser (`architect`)
- Identifier les contrats d'API (`/api/v1`), le modèle de données, les références `F` et `RG`, les frontières transactionnelles et les cas limites.
- Pour un défaut : reproduire le défaut par un test ou une commande avant de corriger.
- Pour une incompatibilité technique : construire un prototype minimal isolé et vérifiable.

### 3. Planifier (`multi-phase-plan`)
- Établir un plan court listant les fichiers concernés, les risques, les dépendances et les commandes exactes de vérification.
- Si une décision majeure (architecture, arbitrage Q1–Q14) est requise, la soumettre avant modification.

### 4. Implémenter (`tdd`)
- Pour toute règle métier (`RG1`–`RG48`) ou correction : écrire d'abord un test JUnit 5 / intégration qui échoue pour la bonne raison (`T-RGxx`).
- Implémenter le minimum nécessaire dans la couche service/domaine, rejouer le test, puis refactoriser proprement.

### 5. Vérifier (`interrogate`)
- Analyser le rayon d’impact et la cause des défauts (`blast-radius`, `why`), retirer le code inutile (`unslop`) et relire le diff : violations de règles métier, failles d'accès (rôle, propriété, filière, année), conditions de course concurrentes, régressions, absence de secrets dans le code/logs.
- Remplacer toute vérification automatique Cursor absente par une revue explicite et des tests déterministes.

### 6. Prouver (`create-verification-skill`)
- Exécuter les commandes réelles (`ant verify`, tests unitaires, tests d'intégration MySQL, build frontend, déploiement WildFly si applicable).
- Distinguer strictement **PASS**, **FAIL**, **BLOCKED** et **PENDING**. Ne jamais simuler un résultat.

### 7. Documenter (`show-me-your-work`, `technical-writing`)
- Produire ou mettre à jour `docs/reports/PHASE_XX_REPORT.md` avec commandes exactes, versions, checksums, résultats, écarts et questions ouvertes.
- S'arrêter à la porte de sortie de la phase pour validation humaine.
