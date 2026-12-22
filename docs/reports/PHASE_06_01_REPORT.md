# Phase 6.1 — Candidat StageENSA 1.0 RC1

Le WAR candidat fonctionne sur les instances WildFly de recette 8800 et 8900. Elles partagent une copie MySQL 26.10.0 isolée. `stageensa_dev` ne fait partie d’aucune des commandes de migration ou de recette de cette phase.

## Corrections

- **RG5.** La désactivation et la réactivation incrémentent une révision du compte sous verrou transactionnel. Spring Security vérifie l’état et la révision persistés avant le traitement de chaque requête API authentifiée. Une session antérieure à la désactivation ne redevient pas valide après réactivation.
- **RG8 et RG46.** Les paramètres initiaux sont de 1 à 2 mois pour l’initiation, de 2 à 3 pour l’été et de 4 à 6 pour le PFE. Le coordinateur peut ajuster les bornes à l’intérieur de ces intervalles académiques. Les deux bornes sont verrouillées ensemble pendant une modification. Les dates utilisent des mois calendaires. Les offres soumises et leurs conventions conservent les bornes appliquées. Les offres antérieures à la migration utilisent les valeurs normatives.
- **Installation.** La migration [schema-v6.sql](../../database/schema-v6.sql) ajoute une révision de session et deux colonnes de durée. Les 35 tables et leurs données sont conservées.

## Preuves

| Vérification | Résultat |
|---|---|
| Java isolé et MySQL 26.10 | 26 tests réussis dans chaque suite après reprise, dont la course entre mises à jour des deux bornes |
| Frontend | TypeScript, ESLint, Vite et 3 tests npm réussis |
| Playwright | Quatre connexions, quatre tableaux de bord vérifiés à 1440, 768 et 390 px, sans débordement horizontal sur ces pages. Menu ouvert et refermé au clavier. Profil étudiant, liens, compétences, CV, filtres combinés, pagination et trois téléchargements CSV vérifiés. [Script](../../scripts/verify-stageensa-ui.cjs) et [captures](../screenshots/phase-06-01). |
| Migration | Schéma v1 à v6 installé sur MySQL vierge. Migration v6 appliquée à la copie du jeu Phase 6. |
| Premier coordinateur | Bootstrap et connexion réussis par HTTP sur le schéma vierge isolé. Le fichier de bootstrap temporaire a été retiré. |
| Révocation inter-instance | [Script HTTP](../../scripts/verify-stageensa-session-revocation.ps1) exécuté sur 8800 et 8900. Nouvelles connexions et anciennes sessions refusées après désactivation. La réactivation autorise une nouvelle session, tandis que la session précédente reste refusée. |
| Concurrence HTTP | Deux sessions entreprise envoient l’acceptation de deux candidatures pour la dernière place, une par serveur. HTTP 200 et 409. Deux sessions de l’étudiant accepté rejouent simultanément la confirmation sur les deux serveurs. HTTP 200 et 200 avec le même identifiant de convention. MySQL confirme une seule candidature confirmée et une seule convention. |
| PDF final | PDF court et PDF de 20 971 520 octets acceptés. HTTP 400 à 20 971 521 octets, pour un texte déguisé et pour un PDF structurellement corrompu. Accès tiers 403. Le téléchargement a conservé l’empreinte du document et les rejets n’ont laissé ni ligne ni fichier. |
| Statistiques et exports | En année de recette, 6 conventions signées pour 5 étudiants distincts parmi 41. MySQL et le tableau concordent. Les trois exports d’une année archivée répondent 200 au coordinateur et 403 à l’étudiant. |
| Archivage et accès | PV archivé lisible par le juré, refusé à l’entreprise. Mutation du PV refusée au coordinateur avec HTTP 409. Ces vérifications couvrent les cas cités. |
| Clôture planifiée | Offre 1 arrivée à échéance clôturée, offre 2 encore publiée et une seule entrée d’outbox après un cycle supplémentaire. Les deux processus étaient actifs sur MySQL. La simultanéité de sélection de l’offre par les deux jobs n’a pas été forcée. |
| Restauration de l’instantané Phase 6 | 60 comptes, 9 conventions, 157 empreintes et 157 chemins de documents vérifiés. Les deux paires de PV restaurées ont gardé leurs notes de 14,40 et 14,80. |
| Nouvel instantané RC1 | 35 tables comparées après restauration dans `stageensa_rc_copyverify`, 168 PDF identiques et 168 références résolues. Les quatre versions de PV ont été retrouvées avec leurs notes et leurs empreintes. |
| Analyse de dépendances | `npm audit` a signalé zéro avis. OSV a répondu pour les 76 coordonnées Java. Quatre avis ont été évalués dans le [backlog](../planning/TECHNICAL_BACKLOG.md). |

Les commandes finales `scripts\antw.cmd verify test-mysql`, `npm.cmd run typecheck`, `npm.cmd run lint`, `npm.cmd test`, `npm.cmd run build -- --configLoader runner`, `npm.cmd audit` et `node scripts/verify-stageensa-ui.cjs` ont réussi. La vérification Ant finale a utilisé les propriétés `build.dir` et `dist.dir` pour reconstruire dans des répertoires isolés. Les 295 fichiers internes du WAR reconstruit sont identiques à ceux du candidat déployé.

## Contrôles HTTP d’accès exécutés

Codes observés sur WildFly avec les ressources fictives de l’année archivée 53. L’enseignant est l’encadrant de la convention 59 et membre du jury de la soutenance 2. L’entreprise est propriétaire de l’offre. Le coordinateur est celui de la filière.

| GET sous `/api/v1/` | Anonyme | Étudiant propriétaire | Autre étudiant | Entreprise | Enseignant | Coordinateur |
|---|---:|---:|---:|---:|---:|---:|
| `auth/me` | 401 | 200 | 200 | 200 | 200 | 200 |
| `offers/60` | 401 | 404 | 404 | 200 | 403 | 200 |
| `applications/111` et ses documents `cv` et `lettre` | 401 | 200 | 403 | 200 | 403 | 200 |
| `conventions/59`, `pdf`, `signed-document`, `amendments` | 401 | 200 | 403 | 200 | 200 | 200 |
| `internships/59` et `reports` | 401 | 200 | 403 | 200 | 200 | 200 |
| `internships/59/final-report/pdf` | 401 | 200 | 403 | 403 | 200 | 200 |
| `defenses/2` et PV `pv/1` et `pv/2` | 401 | 200 | 403 | 403 | 200 | 200 |
| `notifications` et `unread-count` | 401 | 200 | 200 | 200 | 200 | 200 |
| `exports/students-without-internship`, `conventions`, `defenses` pour l’année 53 | 401 | 403 | 403 | 403 | 403 | 200 |
| `parameters` | 401 | 403 | 403 | 403 | 403 | 200 |

Pour les mutations, le navigateur a modifié le profil et le CV du propriétaire. Un dépôt de rapport final avec un compte étudiant tiers a donné 403. La validation d’un PV par le coordinateur sur l’année archivée a donné 409. Les refus inter-instance après désactivation couvrent les lectures et une mutation avec un jeton CSRF obtenu avant la désactivation.

## Binaire et provenance

- [WAR candidat](../../dist/stageensa.war), 70 JAR et frontend de production.
- SHA-256 `E19B750DC2D2D089165E6C2DE3F0FE74CDD13020F6BF51F29CCCDFE3748C838A`. Les deux fichiers déployés ont la même empreinte.
- Commit de base `b633ade0779ba118cac521ec2309f99dcfd43ee4`. Le WAR inclut des modifications locales hors commit. Le manifeste `dist/stageensa-rc1-source-sha256.txt` identifie les entrées de build vérifiées.
- L’inspection du WAR a recherché les doublons, les configurations privées, les JAR et profils de test, les classes d’horloge de recette et l’API Servlet fournie.
- Le contrôle de révision utilise une lecture MySQL par requête API authentifiée. La recette couvre les requêtes suivantes après la désactivation, y compris une session inactive au moment de la réactivation.

## Écarts ouverts

| Identifiants | Cause et impact | Vérification restante |
|---|---|---|
| F6.3, RG13 | Les courses de soutenances sont vérifiées dans MySQL. Les courses HTTP de dernière place et de confirmation sont vérifiées sur deux JVM. | Rejouer sur deux WildFly la numérotation, l’affectation, le planning jury, la validation du PV, l’archivage et la sélection simultanée du job. |
| F7.1, RG44 | L’outbox et des notifications ont des preuves de recette. Les échecs SMTP et le rejeu ne sont pas tracés pour chaque événement requis. | Exercer chaque événement et la reprise SMTP, avec inspection des destinataires et des lignes dédupliquées. |
| F7.4, RG6, RG48 | Les cas vérifiés ne couvrent pas tous les couples ressources, rôles, filières et années. | Compléter les lectures et écritures HTTP par famille ainsi que les exports hors périmètre et les données accentuées. |
| RG46 | Le changement couvre les bornes RG8. | Contrôler les autres valeurs numériques contre l’exigence de paramétrage. |

La [matrice](../design/REQUIREMENTS_TRACEABILITY.md) totalise 76 exigences PASS et 8 PARTIAL. La recette technique reste partielle. Les PDF restent des modèles provisoires et le contrôle académique relève du binôme.
