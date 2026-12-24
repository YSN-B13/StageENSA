# Backlog technique et risques résiduels — StageENSA (Phase 1)

## Préparation de la livraison 1.0.0

Les jobs d’expiration, d’alerte de signature et de rappel de rapport reprennent le verrou de l’année avant de créer une notification ou de muter une candidature. Les paramètres de mention sont livrés par la migration v7. La recette complète RG48, RG46 et les autres exigences encore ouvertes restent suivies dans le [rapport de préparation à la livraison](../reports/FINAL_RELEASE_REPORT.md).

Le job de clôture traite les offres complètes. La course entre deux jobs est vérifiée sur le runtime historique v7. Le [rapport de préparation à la livraison](../reports/FINAL_RELEASE_REPORT.md) détaille les exigences ouvertes et leurs preuves manquantes.

## Mise à jour Phase 6.1

OSV a répondu à la requête groupée de l’inventaire verrouillé de 76 artefacts. Les quatre avis renvoyés sont réévalués ci-dessous. Cette vérification est distincte du contrôle des empreintes des JAR.

| Composant et version | Gravité publiée | Applicabilité et traitement |
|---|---|---|
| Spring Web 6.2.19 | Modérée | Le projet n’utilise pas `EscapedErrors` pour le rendu HTML serveur. [GHSA-549f-4rpc-3rw9](https://github.com/advisories/GHSA-549f-4rpc-3rw9) |
| Spring Web MVC 6.2.19 | Critique | Aucun rendu de fragments SSE ni vue XSLT dans le code et les configurations livrés. [GHSA-j9f9-w8pj-32f8](https://github.com/advisories/GHSA-j9f9-w8pj-32f8) · [GHSA-pc63-qcmh-9cmg](https://github.com/advisories/GHSA-pc63-qcmh-9cmg) |
| Log4j API 2.24.3 | Modérée | Acheminement vers SLF4J sans usage de `MapMessage` ni encodeur JSON Log4j dans l’application. [GHSA-qv9r-c865-cp47](https://github.com/advisories/GHSA-qv9r-c865-cp47) |

L’avis PDFBox examiné traite du module d’exemples, absent du WAR. `npm audit` a renvoyé zéro avis. [Avis Apache PDFBox](https://pdfbox.apache.org/security.html)

Les tableaux suivants conservent les constats historiques de Phase 1 et les versions d’alors. Voir le [rapport de Phase 6.1](../reports/PHASE_06_01_REPORT.md) pour les limites de recette encore ouvertes.

**Mise à jour Phase 3.** La Phase 2 a validé Jackson 2.21.9, PDFBox 3.0.7 pour la lecture des CV et Angus Mail 2.0.5 dans sa distribution fournisseur séparée. Le manifeste courant contient les versions et empreintes de référence. L’ancienne sonde est en lecture seule et la table `phase0_health_probe` était absente de `stageensa_dev` lors de l’inspection. Le profil doit être explicite. Les entrées ci-dessous conservent la traçabilité des constats Phase 1.

> **Règle :** Aucune dépendance n'est modifiée en Phase 1. Ce backlog recense les dettes techniques issues des Phases 0/0.1 et les 15 avis de sécurité OSV.dev vérifiés le 12/12/2026.

---

## 1. Analyse des 15 avis de vulnérabilités OSV.dev (`dependencies.lock.tsv`)

| Artefact (BOM 3.5.16) | GHSA | CVE | Gravité | Version corrigée | Applicabilité StageENSA & Traitement recommandé |
|---|---|---|---|---|---|
| `spring-web:6.2.19` | `GHSA-549f-4rpc-3rw9` | `CVE-2026-59281` | MODERATE | `>= 7.0.9` | XSS via `EscapedErrors` (vues serveur JSP/Thymeleaf). **Non applicable** (API REST JSON + React). |
| `spring-webmvc:6.2.19` | `GHSA-j9f9-w8pj-32f8` | `CVE-2026-47890` | **CRITICAL** | `>= 7.0.9` | Corruption de flux SSE lors du rendu de fragments. **Non applicable** (aucun endpoint SSE ni rendu de fragments utilisé). Décision : conserver BOM 3.5.16, interdire SSE fragments. |
| `spring-webmvc:6.2.19` | `GHSA-pc63-qcmh-9cmg` | `CVE-2026-47884` | **CRITICAL** | `>= 7.0.9` | Path traversal dans `XsltView`. **Non applicable** (`XsltView` non utilisé). Décision : ne jamais activer `XsltView`. |
| `jackson-core:2.21.4` | `GHSA-7hhh-6rmp-j9qf` | `CVE-2026-89425` | HIGH | `>= 2.21.7` | DoS croissance mémoire sur jeton invalide (`UTF8DataInputJsonParser`). **Applicable** sur parsing JSON. Recommandation : montée patch `2.21.7` dès validation en début de Phase 2. |
| `jackson-core:2.21.4` | `GHSA-p6pp-m3f8-5c89` | `CVE-2026-89407` | HIGH | `>= 2.21.7` | ReDoS sur parsing flottant. **Applicable**. Traité par montée patch `jackson-core:2.21.7`. |
| `jackson-databind:2.21.4` | `GHSA-cxp5-3px4-pw24` | `CVE-2026-91777` | HIGH | `>= 2.21.7` | DoS forward-reference. **Applicable**. Traité par montée patch `jackson-databind:2.21.7`. |
| `jackson-databind:2.21.4` | `GHSA-q4xh-88c3-wmh7` | `CVE-2026-68497` | HIGH | `>= 2.21.6` | DoS `Duration`/`XMLGregorianCalendar`. **Applicable**. Traité par montée patch `2.21.7`. |
| `jackson-databind:2.21.4` | `GHSA-wv8q-qhhj-9h54` | `CVE-2026-91776` | HIGH | `>= 2.21.7` | Rétention type ID inconnu. **Applicable** si polymorphisme activé. Traité par `2.21.7` + pas de `DefaultTyping`. |
| `jackson-databind:2.21.4` | `GHSA-5gvw-p9qm-jgwh` | `CVE-2026-59889` | MODERATE | `>= 2.21.5` | Bypass `@JsonView` avec `@JsonUnwrapped`. **Non applicable** si non utilisé ; corrigé en `2.21.7`. |
| `jackson-databind:2.21.4` | `GHSA-5jmj-h7xm-6q6v` | `CVE-2026-54515` | MODERATE | `>= 2.21.5` | Bypass `@JsonIgnoreProperties` insensible à la casse. Corrigé en `2.21.7`. |
| `jackson-databind:2.21.4` | `GHSA-gx83-3vf8-gh7j` | `CVE-2026-83557` | MODERATE | `>= 2.21.6` | `PolymorphicTypeValidator`. **Non applicable** (pas de désérialisation polymorphique). |
| `jackson-databind:2.21.4` | `GHSA-mhm7-754m-9p8w` | *(sans CVE)* | MODERATE | `>= 2.21.5` | Bypass `@JsonView` sur `@JsonTypeInfo`. **Non applicable** ; corrigé en `2.21.7`. |
| `jackson-databind:2.21.4` | `GHSA-vvgp-rfg2-7rr6` | `CVE-2026-77310` | MODERATE | `>= 2.21.5` | SSRF DNS `InetAddress` deserialization. Corrigé en `2.21.7`. |
| `jackson-databind:2.21.4` | `GHSA-wjgm-6hv5-3cvf` | `CVE-2026-19032` | MODERATE | `>= 2.21.6` | Désérialisation `Path`. Corrigé en `2.21.7` (et ne pas exposer `java.nio.file.Path` dans les DTO). |
| `log4j-api:2.24.3` | `GHSA-qv9r-c865-cp47` | `CVE-2026-49844` | MODERATE | `>= 2.25.5` | Encodage `MapMessage` JSON. **Non applicable** (backend de logging = Logback, `log4j-api` présent uniquement via `log4j-to-slf4j`). |

**Action recommandée (soumise à validation avant Phase 2) :** Mettre à niveau le groupe Jackson (`jackson-core`, `jackson-databind`, `jackson-datatype-*`, `jackson-module-parameter-names`) vers `2.21.7` (patch rétrocompatible) avec test de non-régression `scripts\antw.cmd verify`.

---

## 2. Dette technique de prototypage (Phases 0 / 0.1)

| ID | Élément | Risque | Action planifiée (Phase 2) |
|---|---|---|---|
| **TECH-01** | Sonde `GET /api/v1/health?record=true&verifyTx=true` dans `HealthController` | Une requête `GET` effectue des écritures DB (contraire aux règles REST). | Supprimer les paramètres `record`/`verifyTx` de `GET /api/v1/health` dès l'ouverture de la Phase 2 ; ne conserver qu'un `GET /api/v1/health` strictement en lecture seule (`SELECT 1`). |
| **TECH-02** | Profil par défaut `smoke` (`ExampleDS`) dans `application.properties` | Risque de démarrer involontairement sur H2 si `SPRING_PROFILES_ACTIVE=mysql` est omis. | En Phase 2, basculer `spring.profiles.default=mysql` (ou profile `dev` explicite) et réserver `smoke` à des tests dédiés. |
| **TECH-03** | Table `phase0_health_probe` et ses 3 lignes dans `stageensa_dev` | Résidu de prototype dans la base de développement. | Supprimer `HealthProbeEntity` / `HealthProbeRepository` et exécuter `DROP TABLE IF EXISTS phase0_health_probe;` lors de l'initialisation du schéma Phase 2. |
| **TECH-04** | Dépendances futures non encore verrouillées | OpenPDF, Spring Mail / Angus Mail, Mockito (si requis) absents de `dependencies.lock.tsv`. | Ajouter et vérifier leurs empreintes SHA-1/SHA-256 uniquement au début des phases qui les utilisent (Phases 4 et 5). |
