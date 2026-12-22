# Migration de l’architecture StageENSA

La branche `migration/standalone-maven` remplace le build Ant et le déploiement WildFly par un JAR Spring Boot et Tomcat embarqué. Le code métier et les migrations historiques sont conservés. La référence WildFly v7 est le commit `950339e`. Son WAR a été copié dans l’espace de recette local et son SHA-256 est `21BAC243C5A1DE645CA32DD29DCC8A79EA256897EF882AAE8B78C5D36DEF0515`.

## Architecture et dépendances

Java 25, Maven Wrapper 3.9.11, Spring Boot 3.5.16, Tomcat 10.1.55, MySQL et Connector/J 26.10.0, Flyway 11.7.2, PDFBox 3.0.7 et Springdoc 2.10.2. Le BOM Jackson reste en 2.21.9 pour conserver les versions du candidat v7. Le [détail de la transition](MIGRATION_DEPENDENCIES.md) reprend les 76 artefacts historiques et le graphe Maven résolu. Les transactions sont gérées par Spring Data JPA avec HikariCP. React conserve la navigation par fragments, les API et les cookies de session sur la même origine.

- Build et démarrage. Voir les [trois modes d’installation](../../README.md) et la [décision d’architecture](../adr/ADR-002-standalone-maven.md).
- Sécurité. Le JAR conserve les autorisations, CSRF et les contrôles de fichiers privés. Le profil prod impose Secure pour le cookie de session et désactive OpenAPI. Actuator expose la santé sans détails. Les secrets et sauvegardes restent dans les configurations et répertoires locaux ignorés.
- Base. Flyway applique le schéma et les référentiels. Le démarrage normal désactive le baseline automatique et Hibernate utilise `validate`. La vérification v7 compare le DDL de 35 tables à une installation à la collation historique. Elle normalise les compteurs et la répétition du charset déjà imposé par la collation. Flyway 11.7.2 signale que MySQL 26.10 est plus récent que sa matrice testée. La migration v7 et les tests d’intégration ont été effectivement exécutés sur MySQL 26.10.0.

## Recette

| Vérification | Statut et preuve |
|---|---|
| A · Maven Wrapper Windows | PASS. `mvnw.cmd clean verify dependency:tree` a terminé npm ci, Vite, 27 tests Java isolés et l’assemblage. Les 14 cas conditionnels MySQL ont été ignorés par cette suite. |
| B · JAR autonome | PASS sur Windows et Java 25. Démarrage Tomcat, HikariCP, JPA, ressources React et sonde HTTP UP sur la base de référence. |
| C · Docker Compose Linux | PASS dans les conteneurs Linux de Docker Desktop. `docker compose up --build -d --wait` a produit l’image, démarré MySQL 26.10.0 et Spring Boot et rendu les deux services healthy. La sonde HTTP a rendu UP. Le premier démarrage a conduit à étendre la fenêtre de santé à 180 s. |
| D · Base vierge | PASS sur MySQL 26.10.0. Huit migrations jusqu’à v7, 35 tables métier et historique Flyway, puis validation Hibernate. |
| E · Copie v7 | PASS. Restauration de la sauvegarde fictive multi-filières, comparaison DDL, baseline v7, redémarrage Tomcat et validation Hibernate. Deux PV à 14,40 et deux à 14,80 présents après adoption. |
| F · Redémarrage et documents | PASS. Les 173 PDF restaurés ont les mêmes empreintes que la sauvegarde. Le JAR a redémarré sur la copie avec le profil prod et le context-path historique `/stageensa`. La sonde a répondu UP, le téléchargement anonyme 401 et OpenAPI 404. Le cookie de session portait Secure, HttpOnly et SameSite=Lax. Dans Compose, après `down` puis recréation, MySQL conservait les huit migrations et le volume privé conservait le fichier témoin écrit par l’UID 10001. |
| G · Sauvegarde et restauration | PASS. `mysqldump --single-transaction --no-tablespaces --set-gtid-purged=OFF` a exporté la copie autonome. Une seconde restauration dans `stageensa_restore_check_final` a retrouvé les 35 tables métier, le baseline 7, les quatre PV et 173 PDF de même empreinte. SHA-256 du dump de recette `C65C162C7ED880790ECA4E0A33E8F8B0FE78876141AAC3A3FDBA7CE2DA377E7E`. |
| MySQL Failsafe | PASS, 31 réussis. Les trois scénarios de concurrence ont nécessité la lecture de `performance_schema.data_lock_waits`, `data_locks` et `threads` sur l’instance de test. |
| Frontend | PASS, trois tests Vitest 4.1.2. Installation avec `npm ci` et lockfile. |
| Navigateurs et parcours | PASS pour le scénario Playwright sous Edge. Les quatre rôles ont atteint leurs tableaux de bord aux trois largeurs attendues. Le scénario a vérifié l’envoi et le téléchargement du CV ainsi que les exports CSV coordinateur. |
| Mode développement | PASS. Vite et son proxy ont servi la page React et la sonde du JAR. |
| Contrat HTTP | PASS. Les accès avec session à une route API inexistante et à une méthode non prise en charge ont rendu les erreurs JSON 404 `ROUTE_NOT_FOUND` et 405 `METHOD_NOT_ALLOWED`. |
| Notification et reprise SMTP | PASS. Un récepteur SMTP local a rejeté la fixture lors du premier envoi et l’a acceptée lors de la reprise. MySQL indique `ENVOYEE`, une tentative échouée et une date d’envoi renseignée. Le profil Compose `demo` a démarré Mailpit et son interface locale a répondu HTTP 200. |
| macOS | NON EXÉCUTÉ. |

Le candidat autonome obtient un **GO technique** pour les scénarios vérifiés sous Windows et dans les conteneurs Linux de Docker Desktop. Les 78 PASS et 6 PARTIAL de la recette historique gardent leur statut. F6.3 conserve les règles de conflit de salle et de jury, vérifiées par la suite MySQL. Les preuves qui exigent plusieurs instances et une orchestration des courses restent des contrôles de robustesse avancée. Le verdict de livraison académique reste **NO-GO**.

Les tests MySQL `fullLifecycleSignedPdfReportsCommentsAndEvaluation` et `pfeReportSchedulingNotesAndVersionedCorrection` couvrent le stage d’été, le PFE et les versions du PV. Les courses d’archivage ont aussi été rejouées. Les résultats Java sont dans `target/surefire-reports` et `target/failsafe-reports` au moment de l’exécution de chaque suite. Les preuves locales complémentaires sont conservées dans `.phase03-local/migration-audit`.

## Artefacts

Le [JAR autonome](../../target/stageensa.jar) a le SHA-256 `D2AC38B8D7BC8524AE269742782662DAC70F48753488EB7A87283AFEE9A9D7DF`. L’archive contient React et les huit scripts Flyway. La vérification du contenu n’y a trouvé ni H2, ni JUnit, ni Spring Test. Le JAR a répondu UP sur la copie v7.

Le WAR reste disponible dans l’historique Git pour la configuration de build et dans la sauvegarde locale pour le binaire. Les essais ont utilisé un serveur MySQL local isolé et les bases `stageensa_fresh`, `stageensa_reference`, `stageensa_v7_copy` et `stageensa_test`. La base `stageensa_dev` est préservée.
