# Recette académique finale — StageENSA

Cette recette documente la référence autonome `7088f3d`. Les résultats obtenus après la refonte UI et le nettoyage figurent dans le [rapport de nettoyage](../../CLEANUP_REPORT.md).

## Périmètre et décision

Candidat autonome issu de `44914f5`. Référence WildFly v7 conservée à `950339e`. La recette porte sur les sept modules et les six lignes auparavant PARTIAL. Le runtime et les migrations sont ceux du candidat autonome. Les compléments apportés au dépôt portent sur les tests et la documentation.

Le sujet demande quatre profils, l’interface des modules 1 à 7, les règles RG1 à RG48, des tâches planifiées, les PDF et les e-mails, un jeu fictif, les sources, un README et un rapport technique détaillé incluant D1 à D5. La section Technologies recommandées cite Spring Boot 3, Java 17 ou plus, React ou Angular, MySQL ou PostgreSQL et Maven ou Gradle. Elle cite OpenPDF, iText ou JasperReports parmi les recommandations pour les PDF. PDFBox est l’écart retenu à cette recommandation. Les documents générés ont été vérifiés. Les sections Développement et Livrables obligatoires n’imposent aucun serveur Jakarta EE externe. Le JAR Tomcat répond au format backend Spring Boot demandé.

## Validation technique

| Contrôle | Statut et preuve |
|---|---|
| Build Windows et JAR | PASS. `mvnw.cmd -o -B -ntp clean verify` avec cache Maven et cache npm locaux. 27 tests Java isolés réussis. Le JAR embarque React et les migrations Flyway. |
| Frontend | PASS. `npm.cmd --prefix frontend run lint` et `npm.cmd --prefix frontend test`. Trois tests Vitest. |
| MySQL 26.10.0 | PASS pour 33 cas distincts. `mvnw.cmd -Pmysql-integration test-compile failsafe:integration-test failsafe:verify` a validé 32 cas sur la base vierge. Le seul échec concernait la lecture JDBC du test RG46 avant le flush JPA. Après correction, le même cycle avec `-Dit.test=ConventionIntegrationTest#academicNumericParametersArePersistedAndEditableByTheCoordinator` a réussi. Le premier essai sur une base de test réutilisée avait également échoué sur la première page du journal saturée par l’historique. Le test d’audit a réussi sur base vierge. |
| Installation Docker Compose | PASS. `docker compose -p stageensa-academic --profile demo up --build -d --wait` avec le fichier d’environnement local. Les trois conteneurs sont sains sur une installation neuve. Actuator renvoie UP, Mailpit renvoie HTTP 200. La [recette de migration](ARCHITECTURE_MIGRATION_REPORT.md) conserve la preuve de persistance après recréation. |
| Quatre rôles, export et téléchargement | PASS. `node scripts/verify-stageensa-ui.cjs` sous Edge sur la copie autonome. Connexion et tableaux des quatre rôles, trois largeurs, menu clavier, CV envoyé et retéléchargé, exports coordinateur. Le jeu vérifié contient 46 étudiants, 11 entreprises, 39 offres et 78 candidatures. |
| Sauvegardes et historique | PASS. Copie dédiée de l’instantané autonome avec répertoire PDF. Les notes de 14,40 et 14,80/20 sont présentes pour deux versions chacune. La preuve antérieure couvre les 173 empreintes et le redémarrage. |
| SMTP | PASS. Le rejeu réel après refus temporaire, la persistance de la tentative et Mailpit sont documentés dans la [recette de migration](ARCHITECTURE_MIGRATION_REPORT.md). Actualisation des preuves événementielles avec la suite MySQL. |

SHA-256 du JAR de cette recette `D2AC38B8D7BC8524AE269742782662DAC70F48753488EB7A87283AFEE9A9D7DF`. Les journaux locaux associés aux commandes de cette recette sont sous `.phase03-local/migration-audit/academic-*.log`. Les identifiants, sauvegardes et PDF privés restent hors des fichiers versionnés. Les tests ont utilisé des bases dédiées et une copie distincte des documents.

## Conformité fonctionnelle

**84 PASS** couvrent les 36 fonctionnalités et 48 règles de gestion. Les six exigences auparavant PARTIAL sont closes dans la matrice fonctionnelle. Les livrables documentaires obligatoires font l’objet du verdict de livraison.

| Exigence | Preuve académique et régression |
|---|---|
| RG6 | Tests de compte et de profil, accès direct aux pièces par identifiant tiers, refus de l’entreprise non propriétaire, du coordinateur d’une autre filière et de l’enseignant hors encadrement ou jury. Les CSV ont été contrôlés par comparaison SQL sur deux filières. |
| RG48 | Lecture après clôture, refus des mutations métier sur les ressources archivées, maintien des exports. Courses MySQL de clôture avec expiration, alertes de signature, rappels et correction de note. Protections métier au niveau des services de recrutement, conventions, suivi et soutenance. |
| RG46 | Vérification des paramètres persistés et modifiables pour les durées, plafonds, délais, taille du rapport final, durée de créneau et pondérations complémentaires. Les tests existants vérifient bornes, lectures métier et seuils de mention historiques. Le jury de trois enseignants et la notation sur vingt sont les contraintes structurelles explicites de RG39 et RG41. |
| F6.3 | Deux transactions sur MySQL. Premier cas avec deux salles et un jury commun. Second cas avec deux jurys distincts et une salle commune. Un seul créneau concurrent accepté dans chaque cas. Le test PFE conserve le contrôle des créneaux adjacents. |
| F7.1 et RG44 | Les assertions ciblent les deux canaux et les destinataires de l’offre validée (entreprise), de l’entretien et de l’acceptation (étudiant), de la convention validée (étudiant et entreprise), de l’alerte de signature (coordinateur), du retard de rapport (étudiant et encadrant) et de la planification (étudiant et jurés). Les parcours vérifient aussi les PV versionnés et leurs avis. |

Le parcours de stage d’été et celui de PFE sont vérifiés avec les tests MySQL `fullLifecycleSignedPdfReportsCommentsAndEvaluation` et `pfeReportSchedulingNotesAndVersionedCorrection`. Le PFE couvre la note initiale, la demande motivée, la correction et l’intégrité du PV d’origine. Les parcours HTTP historiques restent décrits dans le [rapport RC1](PHASE_06_01_REPORT.md). La [matrice](../design/REQUIREMENTS_TRACEABILITY.md) consigne les résultats par exigence.

## Robustesse avancée

Les essais à deux instances, les matrices exhaustives d’appels HTTP et l’injection de courses sur chaque mutation restent des compléments de robustesse. La concurrence réelle sur les conflits de salle et de jury, le contrôle des périmètres et la lecture seule après archivage restent des critères académiques. Les preuves inter-instance de révocation et de clôture RG13 restent dans le [rapport v7](FINAL_RELEASE_REPORT.md). Une coupure entre l’acceptation SMTP et le commit peut produire un renvoi.

## Limites et validation humaine

**Livraison académique globale en attente.** Les diagrammes D1 à D5 et le rapport technique détaillé ne sont pas présents dans le dépôt inspecté. Rapprocher les livrables du binôme du plan imposé par le sujet. Les rapports de recette et les documents de conception constituent des preuves à annexer. Les modèles PDF portent toujours la mention de modèle provisoire. L’acceptation académique appartient au binôme et à l’évaluateur. Le [scénario de démonstration](../DEMO_SCENARIO.md) décrit la présentation du candidat.
