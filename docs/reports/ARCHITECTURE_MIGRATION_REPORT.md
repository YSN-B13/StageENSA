# Migration de l’architecture StageENSA

La branche `migration/standalone-maven` remplace le build Ant et le déploiement WildFly par un JAR Spring Boot et Tomcat embarqué. Le code métier et les migrations historiques sont conservés. La référence WildFly v7 est le commit `950339e`. Son WAR a été copié dans l’espace de recette local et son SHA-256 est `21BAC243C5A1DE645CA32DD29DCC8A79EA256897EF882AAE8B78C5D36DEF0515`.

## Architecture et dépendances

Java 25, Maven Wrapper 3.9.11, Spring Boot 3.5.16, Tomcat 10.1.55, MySQL et Connector/J 26.10.0, Flyway 11.7.2, PDFBox 3.0.7 et Springdoc 2.10.2. Le BOM Jackson reste en 2.21.9 pour conserver les versions du candidat v7. Le [détail de la transition](MIGRATION_DEPENDENCIES.md) reprend les 76 artefacts historiques et le graphe Maven résolu. Les transactions sont gérées par Spring Data JPA avec HikariCP. React conserve la navigation par fragments, les API et les cookies de session sur la même origine.

- Build et démarrage. Voir les [trois modes d’installation](../../README.md) et la [décision d’architecture](../adr/ADR-002-standalone-maven.md).
- Sécurité. Le JAR conserve les autorisations, CSRF et les contrôles de fichiers privés. Le profil prod impose Secure pour le cookie de session et désactive OpenAPI. Actuator expose la santé sans détails. Les secrets et sauvegardes restent dans les configurations et répertoires locaux ignorés.
- Base. Flyway est chargé d’appliquer le schéma et les référentiels. Le démarrage normal désactive le baseline automatique et Hibernate utilise `validate`. La vérification v7 compare le DDL de 35 tables à une installation à la collation historique. Elle normalise les compteurs et la répétition du charset déjà imposé par la collation.

## Recette

| Vérification | Statut et preuve |
|---|---|
| A · Maven Wrapper Windows | PASS pour le packaging et le graphe Maven. Le build coordonné a terminé npm ci, Vite et les 27 tests Java isolés. Sa première tentative d’assemblage a été interrompue par un téléchargement du plugin JAR. Le packaging a réussi ensuite. |
| B · JAR autonome | PASS sur Windows et Java 25. Démarrage Tomcat, HikariCP, JPA, ressources React et sonde HTTP UP sur la base de référence. |
| C · Docker Compose Linux | En cours de vérification. |
| D · Base vierge | PASS sur MySQL 26.10.0. Huit migrations jusqu’à v7, 35 tables métier et historique Flyway, puis validation Hibernate. |
| E · Copie v7 | PASS. Restauration de la sauvegarde fictive multi-filières, comparaison DDL, baseline v7, redémarrage Tomcat et validation Hibernate. Deux PV à 14,40 et deux à 14,80 présents après adoption. |
| F · Redémarrage et documents | 173 PDF restaurés avec empreintes identiques à la sauvegarde. Rejeu en cours. |
| G · Sauvegarde et restauration | PASS pour la restauration SQL et l’intégrité des fichiers depuis la sauvegarde v7 existante. La copie de recette est indépendante. |
| MySQL Failsafe | Rejeu en cours après correction des droits Performance Schema sur l’instance isolée. |
| Navigateurs et parcours | Rejeu en cours. |
| macOS | NON EXÉCUTÉ. |

Les 78 PASS et 6 PARTIAL de la recette historique gardent leur statut. Le passage au JAR ne clôture aucun des six écarts. Le verdict de livraison reste **NO-GO** pendant la recette.

## Artefacts

Le JAR autonome est produit dans `target/stageensa.jar`. Le WAR reste disponible dans l’historique Git pour la configuration de build et dans la sauvegarde locale pour le binaire. Aucun déploiement GitHub n’a été effectué. Les essais ont utilisé un serveur MySQL local isolé et les bases `stageensa_fresh`, `stageensa_reference`, `stageensa_v7_copy` et `stageensa_test`. La base `stageensa_dev` est préservée.
