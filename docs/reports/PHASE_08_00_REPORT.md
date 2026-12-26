# Phase 8.0 — Réinitialisation et données de démonstration

## Objectif et périmètre autorisé

Reconstruire le jeu de démonstration du schéma `stageensa_dev` sur MySQL local `127.0.0.1:3306`, après sauvegarde, restauration isolée et autorisation explicite. Le périmètre couvre les données, les documents, leur vérification et un commit local.

## État initial constaté et sauvegarde

- MySQL Community Server 26.10.0. La configuration locale désignait `stageensa_dev`. La table d’historique Flyway était absente. Le schéma disposait de 35 tables InnoDB, 1 687 552 octets de données et d’index alloués et quatre comptes actifs, un par rôle. Il ne contenait ni offre, ni candidature, ni convention, ni soutenance.
- Aucun document n’était référencé. Le répertoire configuré par défaut `stageensa-uploads/` était absent. Les dossiers de recette historiques identifiés sous `.phase02-local/` et `.phase03-local/` ont été préservés.
- La sauvegarde a été produite par `mysqldump --single-transaction --skip-lock-tables --no-tablespaces --set-gtid-purged=OFF --skip-masking-policies --routines --events --triggers --hex-blob`. Elle se trouve sous `private/phase-8-0-backup-20261226-170845/` avec un manifeste SHA-256 et l’inventaire documentaire. Le dump mesure 53 817 octets. SHA-256 `2de4944d7288fd60ccc6074b42b5359debc5f3d15de79ff78c0554443a685f9d`.
- La restauration sur le schéma `stageensa_80_restore` d’une instance MySQL indépendante a retrouvé les 35 empreintes `CHECKSUM TABLE … EXTENDED`, les types de colonnes, les index, les clés et les règles de référence. Le dernier dump de contrôle, hors horodatage de fin, correspondait à la sauvegarde juste avant la réinitialisation. Le schéma et l’UUID du serveur ont été contrôlés à nouveau.

## Travaux et décisions

- Le JAR applique les huit migrations existantes, de V1 à V7 avec V1.1. Le seed ajuste les référentiels à IID et GI, crée l’année historique et amorce les deux coordinateurs. Il utilise ensuite les services d’inscription, de recrutement, de convention, de suivi, de jury, de notification et d’archivage.
- [Le lanceur Java](../../scripts/demo/Launch.java) exige un appel explicite, un schéma vide sur une cible autorisée, l’UUID MySQL attendu et un stockage documentaire vide. La vérification seule reste disponible après chargement. Le seed ne fait pas partie du JAR produit. Pendant l’import, l’horloge de scénario pilote les dates et les tâches planifiées sont arrêtées. Le JAR normal reprend l’horloge réelle et les tâches au démarrage. L’envoi d’e-mails est désactivé pour la démonstration.
- Les descriptions d’organisation figurent dans le catalogue fictif et dans les offres associées. Le modèle existant expose les champs raison sociale, secteur, ville et responsable. Les 15 entreprises ont chacune un tuteur, y compris la société refusée et celle en attente. Seules les entreprises validées accueillent des stagiaires. Les contacts et portfolios utilisent `example.test`.
- Les données correspondent au 26 décembre 2026. Deux entretiens et quatre soutenances restent à venir par rapport à cette date. Avec exactement 40 rapports pour 17 conventions signées, certaines périodes comportent des retards intentionnels. Les limites de dépôt sont respectées et un scénario actif contient un rappel de rapport en retard.
- Après autorisation, seul `stageensa_dev` a été supprimé et recréé sur le serveur principal. Le schéma final comprend 36 tables, historique Flyway inclus. Le stockage actif contient 305 fichiers, soit 462 865 octets. Les sauvegardes et les documents de recette historiques se trouvent hors de ce stockage.

## Quantités vérifiées

| Données | Quantité | Répartition ou contrôle |
|---|---:|---|
| Filières et coordinateurs | 2 et 2 | Un coordinateur par filière |
| Étudiants | 40 | 20 IID et 20 GI, dont 14 inscrits en 2026–2027 et 6 en 2025–2026 par filière |
| Enseignants | 10 | Cinq par filière dans le catalogue du seed |
| Entreprises et tuteurs | 15 et 15 | 13 entreprises validées, 1 en attente et 1 refusée |
| Offres | 40 | 18 publiées, 16 clôturées, 2 brouillons, 2 en attente et 2 refusées |
| Candidatures | 100 | 48 soumises, 22 en examen, 2 en entretien, 2 acceptées, 6 refusées et 20 confirmées |
| Entretiens | 30 | 2 futurs et 28 passés |
| Conventions | 20 | 17 signées, 2 validées et 1 brouillon |
| Rapports d’avancement et évaluations | 40 et 12 | Rapports commentés et évaluations après la fin du stage |
| Soutenances et salles | 8 et 4 | 4 soutenances futures et 4 PV validés |
| Années universitaires | 2 | 2026–2027 active et 2025–2026 archivée |
| Pièces PDF | 328 | 305 fichiers privés et 23 documents en base, dont 4 PV |
| Notifications | 465 | 63 lues et 402 non lues à l’issue du seed |

## Traçabilité et preuves

- F1–F7 et RG1–RG48 fournissent les règles utilisées pendant la construction. Le [contrôle du seed](../../scripts/demo/VerifyDemo.java) compte les lignes, recherche les doublons et vérifie les 53 clés étrangères, les dates, l’éligibilité, les plafonds, les jurys et les conflits de créneau. Il ouvre chaque PDF avec PDFBox. Quatre rendus isolés, représentatifs du CV, de la convention signée, du rapport d’avancement et du rapport final, ont également été contrôlés.
- `java scripts/demo/Launch.java target/stageensa.jar --charger-donnees-fictives` charge et contrôle les données. `--verifier-donnees-fictives` répète les contrôles SQL et PDF en lecture seule.
- `mvnw.cmd -o "-Dmaven.repo.local=<cache local>" "-Dnpm.executable=npm.cmd" "-Dfrontend.skip=true" -Pmysql-integration clean verify` a réussi sur `stageensa_test` à `127.0.0.1:34381`. Surefire a exécuté 27 tests avec 16 scénarios réservés au profil d’intégration. Failsafe a exécuté 33 tests MySQL, sans échec ni erreur. La première exécution sous le bac à sable Windows a échoué sur la résolution des chemins documentaires. La relance autorisée a validé ces scénarios.
- Le build frontend, Vitest et ESLint ont réussi via `npm.cmd run build -- --configLoader native`, `npm.cmd test -- --configLoader native` et `npm.cmd run lint`. Vitest a validé trois tests. Le chargeur natif a contourné le refus de lecture du parent du dépôt par esbuild dans cet environnement.
- `node scripts/demo/check-dashboards.cjs` a validé les six connexions Playwright couvrant les quatre rôles, sur l’instance isolée puis sur le JAR principal. Les deux étudiants ont téléchargé leur convention signée sur le JAR principal. En 2026–2027, la coordination affiche 14 étudiants par filière, avec 5 placements IID et 4 GI. En 2025–2026, elle affiche 4 placements dans chacune des deux filières.
- Le contrôle en lecture seule après démarrage du JAR principal a retrouvé les mêmes quantités et les 328 PDF. Les tâches du JAR ont ajouté des rappels de retard à la suite du passage à l’horloge réelle. On compte alors 473 notifications, dont 63 lues, et 36 commentaires.
- Le redémarrage du JAR sur `http://127.0.0.1:8080/` a conservé les empreintes SQL de dix tables métier et les empreintes SHA-256 des 305 fichiers du stockage privé. La sonde Actuator a répondu `UP` après le redémarrage.

## Écarts et décisions

Le lancement JDK dans Docker Compose est documenté. Docker n’était pas disponible sur le poste, donc cette variante reste non exécutée. Flyway avertit que MySQL 26.10 dépasse la version MySQL annoncée par sa matrice embarquée. Les huit migrations ont réussi avec MySQL 26.10.0 pendant cette phase.

## Critères de sortie

| Critère | Statut |
|---|---|
| Sauvegarde, empreinte et restauration indépendante | PASS |
| Réinitialisation ciblée et huit migrations Flyway | PASS |
| Quantités, intégrité, chronologie et PDF | PASS |
| Connexions des quatre rôles, tableaux de bord et téléchargements | PASS |
| Persistance après redémarrage du JAR | PASS |
| Suites existantes Java, MySQL et frontend | PASS |
| Exécution du seed sous Docker Compose | NON EXÉCUTÉ |

La Phase 8.1 attend la validation humaine.
