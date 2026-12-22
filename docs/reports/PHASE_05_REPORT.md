# Phase 05 — Soutenances, résultats et finalisation

## Périmètre et décisions

La phase couvre F6.1–F6.5, F7.1–F7.5 et RG37–RG48. Les décisions RG43 et RG48 ont été approuvées pendant la phase. Une demande de correction motivée peut être acceptée ou refusée par le coordinateur de la filière. Une acceptation crée un nouveau PV et conserve toutes les versions précédentes. Un seul coordinateur, désigné par `stageensa.archive.coordinator-email`, est habilité à clôturer l’année commune.

## Modèle et implémentation

- [Migration Phase 5](../../database/schema-v5.sql) additive. Elle crée `salle`, `rapport_final`, `soutenance`, `membre_jury`, `proces_verbal` et `demande_correction_note`.
- `defenses` gère le rapport final privé, le calendrier, le jury, la saisie, le calcul et les versions du PV. Le gabarit PDFBox indique son statut provisoire.
- `dashboards` agrège la situation de l’étudiant, les statistiques de la filière et les exports CSV. Le taux de placement compte les étudiants distincts ayant une convention signée pour l’année choisie. Les exports neutralisent les formules de tableur dans les champs textuels.
- React utilise les API dans les espaces étudiant, enseignant et coordinateur. Le rôle entreprise conserve le suivi et l’évaluation du tuteur, qui contribue à la note PFE.
- Les API, les rôles et les formats sont documentés dans [API_CONTRACT.md](../design/API_CONTRACT.md). La procédure locale est dans le [README](../../README.md).
- Les échéances sont calculées en heure civile du Maroc. Le créneau et les pondérations sont enregistrés avec la soutenance. La mise à jour d’un poids adapte l’autre dans la même transaction.
- Aucune dépendance ajoutée. Ant et le manifeste vérifient les 76 JAR locaux par SHA-1 et SHA-256. Le WAR utilise les corrections existantes de déploiement WildFly et le gestionnaire JPA local.

## Transactions et sécurité

Le coordinateur configure les salles et planifie uniquement les soutenances des conventions de sa filière. La planification verrouille la convention, la salle et les enseignants par identifiant croissant avant de vérifier les chevauchements `[début, fin[`. Une soutenance par convention et trois rôles de jury distincts sont garantis par les clés relationnelles et les contrôles métier. Deux créneaux adjacents sont autorisés.

Chaque juré accède aux dossiers dans lesquels il est affecté et ne peut modifier que sa propre note. Les fichiers restent hors webroot avec vérification du PDF et autorisation au téléchargement. La note est verrouillée à la validation du PV. Une correction verrouille la soutenance, met à jour la note, enregistre le PV révisé et journalise la décision dans une même transaction. L’archivage laisse accessibles les consultations et exports et bloque les mutations métier. Le paramètre de clôture désigne le compte habilité. Les requêtes métier concurrentes se synchronisent avec la clôture sur la ligne de l’année.

## Traçabilité et preuves

| Exigence | Vérification |
|---|---|
| F6.1, RG37–38 | Rapport final requis avant planification, scope de lecture du rapport, date après fin du PFE |
| F6.2–F6.4, RG39–40, RG44 | Jury distinct avec encadrant, test MySQL de planification concurrente et créneaux adjacents, notifications participants |
| F6.5, RG41–43 | Calcul de 14,40 puis 14,80, bornes, note verrouillée, PV versionné |
| F7.1 et F7.5, RG44–45 | Notifications via l’outbox, audit du planning et des décisions |
| F7.2–F7.4, RG46–47 | Échéances, agrégats, données par filière et année, tests de placement et CSV |
| RG48 | Clôture réservée au coordinateur désigné, lecture des agrégats préservée, mutation de note refusée après clôture |

## Commandes et résultats

- `npm.cmd run typecheck`, `npm.cmd run lint`, `npm.cmd test` et `npm.cmd run build -- --configLoader runner` ont réussi. Deux tests frontend ont été exécutés.
- `scripts\antw.cmd verify test-mysql` a réussi avec 24 tests de la suite isolée et 22 tests MySQL, dont le scénario PFE. Les rapports JUnit se trouvent dans `build/test-reports/` et `build/mysql-test-reports/`.
- La chaîne SQL complète de Phase 1 à Phase 5 a réussi sur MySQL 26.10.0 dans `stageensa_phase05_fresh`. La requête finale a compté 35 tables et zéro soutenance. La migration a aussi réussi sur `stageensa_test` et `stageensa_demo`. Les six conventions de démonstration de Phase 4 ont été conservées.

## Recette WildFly

Sur les instances locales WildFly 41.0.1.Final et la base dédiée `stageensa_demo`, un PFE fictif a été confirmé puis signé. Une copie temporaire du WAR, sur le port 8700, a piloté l’horloge pour exercer les dates réelles du métier. La planification sans rapport final a renvoyé 409. Après dépôt, la soutenance a été convoquée. L’entreprise a reçu 403 à la lecture du rapport final et la saisie de note avant la fin du créneau a été refusée.

L’évaluation tuteur de 15/20 et les notes du jury de 12, 14 et 16 ont donné 14,40/20. Le passage de 14 à 16 après demande motivée et approbation a produit 14,80/20 et le PV version 2. Les deux versions sont consultables. La clôture de l’année fictive a conservé le tableau de bord et le placement de 1 sur 1. Le parcours a téléchargé le CSV des soutenances et une tentative de correction après clôture a renvoyé 409.

Les douze messages fictifs de planification et de publication des deux PV sont au statut `ENVOYEE` dans l’outbox, via le récepteur SMTP local. Le navigateur a montré le résultat et les deux PV à l’étudiant, la note personnelle à la jurée et les agrégats archivés au coordinateur.

Après redéploiement du WAR final sur les ports 8600 et 8700, les sondes ont répondu `UP`. L’accès anonyme a été refusé et le compte étudiant a retrouvé l’archive, le PV initial et la note révisée de 14,80/20 sur les deux instances. Les fichiers déployés ont la même empreinte SHA-256 que `dist/stageensa.war`. L’inspection du WAR confirme l’absence de l’horloge temporaire, des profils et dépendances de test et des configurations privées.

- [Résultat PFE et versions du PV](../screenshots/phase-05/resultat-pfe.jpg)
- [Tableau de bord de la filière et archives](../screenshots/phase-05/tableau-coordination-archive.jpg)
- [PV révisé de démonstration](../screenshots/phase-05/pv-demonstration.pdf), rendu vérifié visuellement sur une page A4

## Critères de sortie

| Critère | Statut |
|---|---|
| Build Ant et frontend, régressions | PASS |
| Migrations sur base vierge et existante | PASS |
| Règles PFE, concurrence MySQL, version du PV et archives | PASS dans la suite MySQL |
| Recette API, PDF et écrans sur WildFly | PASS |
| Notifications SMTP de Phase 5 | PASS — 12 messages fictifs |

Le PDF officiel du PV institutionnel demeure à fournir pour une utilisation administrative. Toute validation de livraison relève du binôme.
