# Phase 04 — Conventions, encadrement et suivi des stages

## 1. Résumé exécutif

La Phase 4 prolonge la confirmation de candidature par le dossier de convention, la signature, les avenants et le suivi du stage. La migration additive conserve les conventions de Phase 3. La recette s’appuie sur deux instances WildFly, MySQL 26.10 et les quatre rôles. Le modèle PDF livré est provisoire.

## 2. Fonctionnalités implémentées

- Dossier et tuteur professionnel, soumission, refus motivé, correction, validation, annulation avant signature.
- PDF numéroté, dépôt privé et versionné de l’exemplaire signé, enregistrement de signature, avenants.
- Affectation, tableau de suivi, dépôt des rapports, commentaires, évaluation et résultat hors PFE.
- Notifications internes et outbox, audit des décisions, paramètres et garde d’archivage.

Les composants principaux sont dans `backend/src/main/java/ma/ensa/stageensa/conventions/`, `supervision/` et `frontend/src/conventions.tsx`. Le module de candidatures conserve la création atomique du brouillon de Phase 3.

## 3. Décisions métier appliquées

Les décisions Q6–Q12 et les précisions approuvées sont consignées dans [BUSINESS_DECISIONS.md](../design/BUSINESS_DECISIONS.md). Une annulation de convention conserve la candidature, la place et l’état de l’offre. Les enseignants actifs sont admissibles et l’affectation relève du coordinateur de la filière de la convention. Le tuteur est rattaché à une entreprise. Le compte entreprise auteur et le tuteur restent identifiables séparément.

## 4. Modifications de la base de données

[`schema-v4.sql`](../../database/schema-v4.sql) étend `convention` et ajoute la séquence civile, les tuteurs, les dépôts signés versionnés, les avenants, les rapports, les commentaires, les critères, les évaluations et leurs notes. Les relations et contraintes protègent les identifiants, l’unicité des numéros et l’unicité de l’évaluation. Les annexes sont liées à la convention et à son rattachement académique historique.

MySQL 26.10.0 a exécuté les migrations et les référentiels sur une base vierge dédiée. La requête finale a compté 29 tables, 0 convention et 5 critères initiaux. La migration sur bases existantes a conservé 4 conventions de test sur 4 et 1 convention de démonstration sur 1.

## 5. Dépendances

Aucune dépendance ajoutée. PDFBox 3.0.7, Spring Mail et Angus Mail sont réutilisés. Ant a vérifié les 76 entrées du manifeste par SHA-1 et SHA-256.

## 6. Endpoints REST

Le [contrat Phase 4](../design/API_CONTRACT.md#module-4--conventions-et-avenants) décrit les conventions, avenants et tuteurs. Les routes sous `/internships`, `/reports` et `/evaluation-criteria` exposent l’affectation et le suivi. L’API conserve le préfixe `/api/v1`, la session serveur, les erreurs REST et la protection CSRF.

## 7. Cycle de vie

`BROUILLON → A_VALIDER → VALIDEE → SIGNEE`. Un refus motivé mène à `REFUSEE`, puis l’entreprise peut revenir en brouillon. Le coordinateur peut passer à `ANNULEE` avant signature. La date de début exclut la validation et l’enregistrement de la signature à partir de ce jour, selon l’heure civile du Maroc.

## 8. PDF et gestion documentaire

Le numéro suit `CONV-ANNEE-NNNN`, avec une séquence par année civile. Le PDF A4 comporte les parties, la période, les missions, la gratification et les emplacements pour signatures. Le modèle est identifié comme provisoire. Le PDF validé est conservé en base et les pièces déposées sont contrôlées par le stockage PDF privé, hors webroot. Leur téléchargement exige une autorisation sur la ressource.

## 9. Signatures et avenants

L’étudiant ou l’entreprise dépose un PDF signé avant l’enregistrement de la signature par le coordinateur. L’encadrant doit déjà être affecté. Un avenant approuvé applique le sujet, les missions, les dates et la gratification. Les PDF d’origine restent inchangés.

## 10. Encadrement et suivi

L’affectation compte les étudiants distincts par enseignant et année universitaire, convention validée ou signée. La fenêtre de dépôt et l’échéance se calculent à partir des dates effectives et des paramètres enregistrés à la validation. Le rappel de rapport est dédupliqué par échéance. Les commentaires sont en ajout seul et attribués à l’enseignant affecté ou au compte entreprise agissant pour le tuteur.

## 11. Évaluations

Après la fin du stage, l’entreprise peut saisir une évaluation du tuteur pour chaque convention signée. Chaque critère actif reçoit une note de 0 à 20. Les libellés et notes sont conservés à la saisie. Le calcul utilise une moyenne simple avec arrondi au centième `HALF_UP`. Pour les stages hors PFE, le résultat reprend la note du tuteur et le seuil d’admission enregistré avec la convention.

## 12. Gestion transactionnelle

Le service utilise `JpaTransactionManager`. Les transitions et opérations de suivi verrouillent la convention. L’affectation verrouille ensuite l’enseignant et calcule la charge après acquisition. Les écritures de numérotation, audit et outbox restent dans la transaction métier. Les dépôts suppriment le fichier en cas de rollback. Les jobs verrouillent la convention et vérifient la clé d’événement avant notification.

## 13. Tests de concurrence

Les scénarios MySQL utilisent des appels de services concurrents et des transactions distinctes. Ils couvrent l’approbation répétée, l’attribution de deux numéros distincts, la signature concurrente à l’annulation, la limite d’affectation, l’évaluation unique et le rejeu des tâches. Le test de rollback vérifie aussi la restauration du statut, du PDF, de la séquence, de l’audit et de la notification après un échec. Le scénario de signature vérifie qu’un rejeu conserve le même état.

## 14. Interfaces et captures

Les espaces étudiant, entreprise, enseignant et coordinateur partagent l’identité visuelle existante et utilisent les API de Phase 4. Les quatre espaces ont été contrôlés dans le navigateur. Les décisions du coordinateur ont aussi été exercées par HTTP authentifié.

- [Convention signée côté étudiant](../screenshots/phase-04/etudiant-convention-signee.jpg)
- [Conventions affectées côté enseignant](../screenshots/phase-04/enseignant-stages-encadres.jpg)
- [Avenant approuvé côté entreprise](../screenshots/phase-04/entreprise-avenant.jpg)
- [Registre de la filière côté coordinateur](../screenshots/phase-04/coordinateur-conventions.jpg)
- [Stage terminé, rapport commenté et évaluation](../screenshots/phase-04/stage-termine-rapport-evaluation.jpg)
- [PDF de démonstration généré par WildFly](../screenshots/phase-04/convention-demonstration.pdf)

## 15. Matrice de traçabilité

| Exigences | Implémentation | Preuve ciblée |
|---|---|---|
| F4.1, RG24 | `ApplicationService`, `DraftConvention` | Régression de confirmation et migration existante |
| F4.2, RG25 | `ConventionService`, `ConventionPolicy` | Dossier complet, dates et gratification |
| F4.3, RG26–27 | `ConventionService` | Refus motivé, dates limites et approbation |
| F4.4, RG30 | `ConventionPdf`, `ConventionNumbers` | Lecture PDF et numérotation concurrente |
| F4.5, RG28–29 | `SignedDocument`, `ConventionAlertJob`, `AvenantService` | PDF invalide, signature, alerte à J-7, annulation et préservation des PDF |
| F5.1, RG31–32 | `ConventionAccess`, `ConventionService` | Accès selon affectation et plafond concurrent |
| F5.2, RG33–34 | `SupervisionService`, `ProgressReportReminderJob` | Dates de dépôt, dépôt PDF, rappel dédupliqué |
| F5.3, RG35 | `SupervisionService` | Commentaires et auteur habilité |
| F5.4, RG36 | `SupervisionService` | Critères, bornes, note et évaluation unique |
| RG6, RG44–46, RG48 | Contrôles de périmètre, audit, outbox et paramètres | Scénarios d’isolation, historique, paramètres et archivage |

## 16. Tests et builds

- `npm.cmd run typecheck`, `npm.cmd run lint`, `npm.cmd test` et `npm.cmd run build -- --configLoader runner` ont réussi, dont 2 tests frontend. L’option Vite concerne l’accès au chargeur de configuration dans l’environnement Codex.
- `scripts\antw.cmd verify` a compilé et exécuté 20 tests réussis, puis produit `dist/stageensa.war`.
- La fixture historique SQL du test de rollback des candidatures a été complétée avec `gratification_prevue=false`. Le test conserve son assertion de rollback.
- `scripts\antw.cmd verify test-mysql` a réussi. Après ajout du cas de rollback, `scripts\antw.cmd test-mysql` a réussi avec 21 tests, aucun échec, dont 7 scénarios ciblant les conventions et l’encadrement. Les rapports JUnit se trouvent dans `build/test-reports/` et `build/mysql-test-reports/`.

## 17. Déploiement

Le WAR contient 70 JAR sans doublon d’entrée, sans JAR de test, profil local ou API Servlet fournie. Il contient le frontend de production et le descripteur d’isolation WildFly. Le déploiement de recette cible `stageensa_demo` sur deux instances WildFly locales. Le contexte `/stageensa` et la sonde de santé ont répondu sur le port 8600.

La convention fictive `CONV-2026-0001` a été soumise, refusée avec motif, corrigée, approuvée, affectée et signée. L’approbation HTTP sans CSRF et la consultation par une enseignante sans affectation ont renvoyé 403. Après l’avenant, le PDF A4 d’une page a conservé son empreinte SHA-256. Le rendu du PDF a été vérifié visuellement avec Poppler.

Une copie de recette temporaire sur le port 8700 a injecté une horloge contrôlée dans le fournisseur existant. Les règles de dates ont été exécutées via HTTP. Le stage fictif `CONV-2026-0002` a produit un rapport en retard, deux commentaires, un refus d’évaluation prématurée (409) puis une note de 15/20 avec la mention Bien. Le jeu local dédié compte 38 étudiants, 11 entreprises, 32 offres et 70 candidatures. Il contient un stage actif avec rapport, un stage terminé évalué et des conventions en brouillon, en attente et validée. L’horloge de recette est absente du WAR final.

Le WAR final a ensuite été redéployé sur la seconde instance. Les deux instances ont renvoyé le rapport, ses deux commentaires et la note. Les rejeux HTTP de l’enregistrement de la signature sur les deux instances ont conservé une seule ligne de signature dans l’audit. Deux courriels de signature et un courriel d’évaluation ont été reçus par le SMTP local, avec le statut `ENVOYEE` dans MySQL. Les deux copies déployées ont la même empreinte SHA-256 que le WAR livré.

Le rechargement de WildFly 41.0.1.Final avec `jboss-cli --connect --controller=127.0.0.1:10610 --command=:reload` a redémarré les services de l’instance secondaire. Une nouvelle session étudiant sur le port 8700 a relu la note de 15/20 et les deux commentaires après le retour de la sonde à `UP`.

## 18. Risques et limites

Le modèle PDF institutionnel officiel n’était pas disponible. Le document de démonstration le précise. Les droits et dates de dépôt sont contrôlés côté serveur. L’enregistrement de la signature termine le workflow applicatif à partir d’un PDF déposé. La vérification d’une signature électronique certifiée ne faisait pas partie du dossier approuvé.

## 19. Critères de sortie

| Critère | Statut au dernier contrôle |
|---|---|
| F4.1 à F4.5, F5.1 à F5.4 et RG24 à RG36 | PASS — scénarios MySQL, recette HTTP et traçabilité section 15 |
| Préservation des conventions existantes | PASS — test et démonstration |
| PDF généré, numéro unique, immutabilité, avenants | PASS — recette WildFly et concurrence MySQL |
| Affectations et plafond, rapports, commentaires et évaluations | PASS — intégration MySQL avec horloge contrôlée |
| Tâches planifiées et concurrence MySQL | PASS — exécution des services et rejeu des jobs sur MySQL |
| Build frontend et régressions Ant isolées | PASS |
| Interfaces sur API réelles et déploiement WildFly | PASS — captures des quatre rôles et recette HTTP |
| Notifications internes et e-mails | PASS — navigateur, outbox et SMTP local |
| Inspection du WAR pour les profils, JAR de test et configurations locales | PASS |

## 20. Préparation de la Phase 5

Le résultat hors PFE et les évaluations du tuteur sont disponibles. Les conventions signées de type PFE pourront servir au futur module de soutenance. Le jury, le rapport final PFE, la note du jury et le procès-verbal restent à traiter après validation humaine.
