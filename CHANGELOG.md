# Historique des versions

## 1.0.0

- Portail de gestion des stages et PFE pour les quatre rôles, de l’inscription à l’archivage.
- Gestion par filière des validations des étudiants, des autorisations des entreprises et des décisions de publication des offres.
- Entretiens replanifiables et approbations électroniques internes de conventions PDF, avec maintien du dépôt manuel signé.
- Suivi des stages, soutenances PFE, calcul des notes, procès-verbaux, statistiques et exports CSV.
- Dispatcher SMTP avec transaction par message, identifiant stable et conservation du résultat incertain.
- Distribution Maven Wrapper et Docker Compose, jeu de démonstration, CI et guide de vérification.

[Notes de version](docs/RELEASE_NOTES_1.0.0.md) · [Recette finale](docs/reports/FINAL_ACCEPTANCE_REPORT.md)

## Nettoyage du candidat autonome

- Sauvegarde de la refonte UI des quatre rôles et de sa recette visuelle.
- Installation du schéma par Flyway et suppression des scripts SQL de préparation historique.
- Scripts de recette compatibles avec l’URL à la racine de Tomcat et captures générées hors des preuves versionnées.
- Documentation du JAR, de Compose et de la reprise des données. La référence historique est repérée par `legacy-wildfly-v7`.

## Migration autonome

- Build Maven Wrapper et JAR Spring Boot avec Tomcat et frontend React embarqués.
- Installation MySQL par Flyway et adoption explicite d’une copie de schéma v7 vérifiée.
- Configuration externe, Docker Compose, sonde Actuator et OpenAPI en développement.

## Vérifications du candidat historique

- Les jobs d’expiration et de rappel respectent le verrou transactionnel de l’archivage.
- Les seuils de mention sont configurables et figés à la validation de la convention.
- Playwright est verrouillé pour la recette des quatre rôles.

- Le job de clôture traite les offres dont toutes les places ont été confirmées, en plus des offres arrivées à échéance.
- La clôture planifiée prend le verrou de l’année universitaire afin de respecter son archivage.
- Une régression vérifie la clôture par capacité, les réservations seules, le rejeu et l’absence de clôture sur une année archivée.
