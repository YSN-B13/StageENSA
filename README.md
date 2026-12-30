# StageENSA 1.0.0

StageENSA centralise les stages et projets de fin d’études de l’ENSA Khouribga. Le portail suit le dossier depuis l’inscription et la candidature jusqu’à l’évaluation, la soutenance et l’archivage. Il donne aux équipes de coordination des indicateurs par filière et conserve l’historique des décisions.

Les [notes de version](docs/RELEASE_NOTES_1.0.0.md), le [guide de démonstration](docs/DEMO_SCENARIO.md) et les [comptes fictifs](DEMO_ACCOUNTS.md) accompagnent le livrable.

![Page de connexion de StageENSA](docs/screenshots/v1.0.0/connexion.png)

## Quatre espaces utilisateurs

| Rôle | Principales actions |
|---|---|
| Étudiant | Compléter son profil, consulter le catalogue, postuler, suivre la convention et déposer ses rapports. |
| Entreprise | Demander des autorisations de recrutement, publier des offres, traiter les candidatures, planifier les entretiens et évaluer les stagiaires. |
| Enseignant | Encadrer, commenter les rapports et saisir les notes des soutenances dont il est juré. |
| Coordinateur | Valider les dossiers de sa filière, affecter les encadrants, organiser les soutenances et exploiter les tableaux de bord et exports. |

Les sept modules couvrent les comptes et la sécurité, les offres, les candidatures et entretiens, les conventions, l’encadrement et le suivi, les soutenances et notes, puis les notifications et tableaux de bord.

Les six extensions ajoutent l’administration locale des filières et coordinateurs, la validation des étudiants, les autorisations et publications par filière, le cycle complet des entretiens, l’approbation électronique interne des conventions et les indicateurs filtrés de coordination.

## Architecture et prérequis

- Le JAR Java 25 regroupe un backend Spring Boot 3.5.16, l’API REST `/api/v1`, Tomcat embarqué et le frontend React 19 compilé avec TypeScript et Vite. Spring Security gère les sessions et la protection CSRF. Spring Data JPA et Flyway s’appuient sur MySQL 26.10.0. PDFBox génère les documents et Spring Mail remet les notifications SMTP. [ADR-002](docs/adr/ADR-002-standalone-maven.md)
- Pour le build natif, installer un JDK 25, Node.js 22.23.3 et npm 10.9.9. Le premier build récupère Maven 3.9.11 et les dépendances depuis Maven Central et le registre npm. Sous Windows, utiliser PowerShell et `mvnw.cmd`. Sous Linux et macOS, utiliser un shell POSIX, `unzip` dans le `PATH` et `./mvnw`. Le Wrapper valide le SHA-256 de la distribution ZIP.
- Pour Compose, installer Docker et Compose v2 ou ultérieur avec un moteur en mode conteneurs Linux. Les images fournissent Java et Node. Les données et documents résident dans des volumes dédiés.

Le build natif Windows et les commandes de CI sous Linux ont été vérifiés, ainsi que l’installation Compose sur des volumes neufs. macOS est documenté, sans campagne de vérification locale. [Rapport final](docs/reports/FINAL_ACCEPTANCE_REPORT.md)

## 1. Docker Compose

Installer Docker avec Compose et le mode conteneurs Linux. Copier `.env.example` vers `.env` avec `Copy-Item .env.example .env` sous PowerShell ou `cp .env.example .env` sous Linux et macOS. Définir les deux mots de passe MySQL. Pour provisionner le premier coordinateur sur une base vide, renseigner les champs `STAGEENSA_BOOTSTRAP_*` et régler `STAGEENSA_BOOTSTRAP_ENABLED=true`. Le mot de passe du coordinateur doit compter au moins 12 caractères et au plus 72 octets UTF-8. Après la création du compte, désactiver le bootstrap dans `.env` et relancer Compose pour appliquer la configuration.

```sh
docker compose up --build -d --wait
docker compose ps
```

Ouvrir [StageENSA](http://localhost:8080/) et vérifier la disponibilité sur [Actuator](http://localhost:8080/actuator/health). Pour diagnostiquer le démarrage, utiliser `docker compose logs -f app`. Compose conserve MySQL dans `mysql-data` et les PDF dans `stageensa-documents`. Utiliser `docker compose down` pour arrêter les conteneurs en conservant leurs volumes.

Pour la démo, régler `STAGEENSA_MAIL_ENABLED=true` dans `.env`, puis lancer `docker compose --profile demo up --build -d --wait`. Mailpit réceptionne les e-mails de test sur le réseau Compose. Sa boîte est consultable sur [Mailpit](http://localhost:8025/).

## 2. JAR autonome

Utiliser Java 25 et MySQL 26.10.0. Pour une instance locale, créer la base et un compte dédié depuis une session d’administration MySQL. Remplacer `<mot-de-passe-local>` avant d’exécuter les commandes.

```sql
CREATE DATABASE stageensa CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'stageensa'@'localhost' IDENTIFIED BY '<mot-de-passe-local>';
GRANT ALL PRIVILEGES ON stageensa.* TO 'stageensa'@'localhost';
```

Flyway applique treize migrations au démarrage. Hibernate valide ensuite le schéma. Renseigner les variables dans l’environnement du processus ou copier `config/stageensa-local.properties.example` vers `config/stageensa-local.properties`, renseigner les identifiants, puis charger ce fichier privé avec `--spring.config.additional-location=file:./config/stageensa-local.properties`. Pour charger le jeu fictif, exécuter le seed sur la base vierge avant ce premier démarrage.

| Variable | Valeur attendue |
|---|---|
| `STAGEENSA_DB_URL` | URL JDBC. Exemple local `jdbc:mysql://localhost:3306/stageensa?connectionTimeZone=UTC`. En production, configurer TLS avec vérification d’identité selon le serveur MySQL. |
| `STAGEENSA_DB_USER`, `STAGEENSA_DB_PASSWORD` | Identifiants du compte MySQL dédié. |
| `STAGEENSA_UPLOAD_DIR` | Répertoire privé persistant accessible en lecture et en écriture à l’utilisateur Java. |
| `STAGEENSA_PUBLIC_URL` | URL publique facultative du portail. Elle fournit des liens absolus dans les courriels de convocation. Le lien interne au dossier reste disponible dans l’application. |
| `SERVER_PORT`, `SERVER_CONTEXT_PATH` | Port et préfixe URL facultatifs. Par défaut, port 8080 à la racine. |
| `SPRING_PROFILES_ACTIVE` | `dev` par défaut. Utiliser `prod` derrière HTTPS pour imposer le cookie Secure et désactiver OpenAPI. |
| `STAGEENSA_SMTP_HOST`, `STAGEENSA_SMTP_PORT` | Serveur SMTP et port. Activer l’envoi avec `STAGEENSA_MAIL_ENABLED=true`. |
| `STAGEENSA_SMTP_USERNAME`, `STAGEENSA_SMTP_PASSWORD` | Identifiants SMTP si requis. |
| `STAGEENSA_SMTP_AUTH`, `STAGEENSA_SMTP_STARTTLS` | Activer l’authentification et STARTTLS si le serveur le demande. |
| `STAGEENSA_SMTP_CONNECTION_TIMEOUT_MS`, `STAGEENSA_SMTP_READ_TIMEOUT_MS`, `STAGEENSA_SMTP_WRITE_TIMEOUT_MS` | Délais SMTP en millisecondes, à 3 000 par défaut pour chaque opération. Sur Compose, les transmettre au service `app` via une surcharge si le relais exige des délais différents. |

Le dispatcher examine jusqu’à 20 messages par passage, avec un délai de 30 secondes entre les passages. Chaque envoi verrouille une seule ligne d’outbox dans une transaction dédiée. La colonne `tentatives` compte les échecs. Le message passe à `ECHEC` au cinquième échec.

Le `Message-ID` reste stable pour une même ligne d’outbox. Si le résultat de la remise est incertain, `last_error` conserve `SMTP_RESULTAT_INCERTAIN`, même après une reprise réussie. Après une acceptation SMTP suivie d’une perte d’acquittement ou d’une interruption avant le commit MySQL, le rejeu peut occasionner une seconde remise physique. Le relais peut traiter les deux messages malgré un identifiant identique.

```sh
java -jar target/stageensa.jar
# Variante avec un fichier de configuration local
java -jar target/stageensa.jar --spring.config.additional-location=file:./config/stageensa-local.properties
```

Avec le JAR de distribution, lancer `java -jar stageensa.jar` depuis son répertoire après avoir comparé son empreinte avec `stageensa.jar.sha256`.

Le JAR inclut les fichiers React. La sonde `GET /actuator/health` communique l’état sans détail interne. Le profil `dev` sert OpenAPI sur `/v3/api-docs` et Swagger UI sur `/swagger-ui.html`.

Pour utiliser un Mailpit local avec le JAR autonome, régler `STAGEENSA_MAIL_ENABLED=true`, `STAGEENSA_SMTP_HOST=127.0.0.1` et `STAGEENSA_SMTP_PORT=1025` dans l’environnement du JAR. L’interface de Mailpit utilise le port 8025 par défaut.

### Reprise d’une base v7

1. Arrêter les écritures. Pour un transfert logique entre instances sans reprise de réplication, sauvegarder MySQL avec `mysqldump --single-transaction --no-tablespaces --set-gtid-purged=OFF` via un fichier client privé. Sur MySQL 26.10, le dump applicatif StageENSA peut utiliser `--skip-masking-policies` avec le compte dédié au schéma. Copier intégralement le répertoire des documents en conservant les noms et calculer les empreintes des sauvegardes.
2. Restaurer la sauvegarde SQL sur la même version MySQL dans une base dédiée, par exemple `stageensa_v7_copy`. Restaurer les fichiers dans un répertoire indépendant et comparer les empreintes. Utiliser les variables du runtime pour désigner cette copie.
3. Sur le même MySQL, initialiser une base de référence vierge par un démarrage normal du JAR. Renseigner ensuite `STAGEENSA_BASELINE_REFERENCE_URL`, `STAGEENSA_BASELINE_REFERENCE_USER` et `STAGEENSA_BASELINE_REFERENCE_PASSWORD` vers cette référence.
4. Vérifier les définitions SQL et appliquer le baseline pendant la fenêtre sans écritures. Comparer également les référentiels et les comptes, les notes et les documents attendus avec la sauvegarde.
5. Redémarrer le JAR sur la copie et valider la recette avant toute bascule. Conserver l’original et sa sauvegarde.

```sh
java -jar target/stageensa.jar --check-legacy-v7
java -jar target/stageensa.jar --baseline-legacy-v7
java -jar target/stageensa.jar
```

Le contrôle v7 compare la définition des 35 tables, leurs colonnes, index et contraintes, en ignorant les compteurs d’auto-incrément. Si une définition diffère, déterminer la version et l’écart à partir des scripts `backend/src/main/resources/db/migration`. Corriger la copie avec une migration contrôlée et reprendre le contrôle. Flyway garde le baseline automatique désactivé.

## 3. Développement et tests

Installer Java 25 et Node 22 avec npm. Le Maven Wrapper télécharge Maven et les dépendances. Le build coordonné exécute `npm ci` puis `npm run build` et produit `target/stageensa.jar`.

| Commande | Windows (PowerShell) | Linux/macOS |
|---|---|---|
| Build et tests isolés | `.\mvnw.cmd clean verify` | `./mvnw clean verify` |
| Démarrer Spring Boot | `.\mvnw.cmd -Dfrontend.skip=true spring-boot:run` | `./mvnw -Dfrontend.skip=true spring-boot:run` |
| Démarrer Vite dans un autre terminal | `npm.cmd --prefix frontend ci`, puis `npm.cmd --prefix frontend run dev` | `npm --prefix frontend ci`, puis `npm --prefix frontend run dev` |
| Tests MySQL | `.\mvnw.cmd -Pmysql-integration verify` | `./mvnw -Pmysql-integration verify` |
| Tests frontend | `npm.cmd --prefix frontend test` | `npm --prefix frontend test` |
| Vérifications frontend | `npm.cmd --prefix frontend run typecheck`, `run lint`, `run build` | `npm --prefix frontend run typecheck`, `run lint`, `run build` |

Le proxy Vite transmet `/api` au port 8080. Ajuster `STAGEENSA_VITE_BACKEND` et `SERVER_CONTEXT_PATH` si nécessaire. L’option `-Dfrontend.skip=true` sert au développement du backend et à Docker, qui fournit son propre `frontend/dist`.

Pour les tests MySQL, fournir une base vierge dédiée nommée `stageensa_test` et renseigner `STAGEENSA_TEST_DB_URL`, `STAGEENSA_TEST_DB_USER` et `STAGEENSA_TEST_DB_PASSWORD`. Flyway crée son schéma. Sur l’instance isolée, le compte de test doit pouvoir lire `performance_schema.data_lock_waits`, `performance_schema.data_locks` et `performance_schema.threads` pour observer les verrous. Les rapports Java se trouvent dans `target/surefire-reports` et `target/failsafe-reports`.

Le scénario navigateur `node scripts/verify-stageensa-ui.cjs` utilise quatre comptes fictifs, un PDF de test et la variable `STAGEENSA_RECETTE_URL`. Il écrit ses captures dans `output/playwright/recette` par défaut. Voir les variables du script et les données de recette dans le [scénario de démonstration](docs/DEMO_SCENARIO.md).

Les résultats de livraison, les exigences académiques et les preuves de robustesse sont consignés dans le [rapport de recette finale](docs/reports/FINAL_ACCEPTANCE_REPORT.md). Vérifier l’empreinte du JAR assemblé avec `Get-FileHash target/stageensa.jar` sous Windows, `sha256sum target/stageensa.jar` sous Linux ou `shasum -a 256 target/stageensa.jar` sous macOS.

La [CI GitHub Actions](.github/workflows/ci.yml) utilise un service MySQL éphémère et des identifiants de test dédiés. Elle exécute le Maven Wrapper avec le profil `mysql-integration`, puis TypeScript, ESLint, Vitest et Vite.

## 4. Données de démonstration reproductibles

Le jeu de la Phase 8.0 couvre IID et GI, une année active et une année archivée. Les identifiants fictifs et les parcours figurent dans [DEMO_ACCOUNTS.md](DEMO_ACCOUNTS.md). Les états sont construits par les services métier, à partir d’un calendrier fixé au 26 décembre 2026. Les tâches planifiées reprennent au démarrage normal de l’application et traitent les échéances selon l’horloge réelle.

Utiliser un JDK 25 et un JAR StageENSA. Créer un schéma vierge nommé `stageensa_demo` et préparer un répertoire documentaire neuf. Le lanceur vérifie le schéma, l’UUID du serveur et le stockage avant de lancer Flyway. Il refuse un schéma ou un dossier déjà peuplé. Le seed s’exécute explicitement depuis les sources avec le JAR de distribution ou le JAR assemblé localement.

| Variable du seed | Valeur pour une exécution locale |
|---|---|
| `STAGEENSA_DEMO_DB_URL` | `jdbc:mysql://127.0.0.1:3306/stageensa_demo` |
| `STAGEENSA_DEMO_SERVER_UUID` | Résultat de `SELECT @@server_uuid;` sur l’instance choisie. |
| `STAGEENSA_DEMO_DB_USER`, `STAGEENSA_DEMO_DB_PASSWORD` | Identifiants MySQL du schéma dédié. Les fournir dans un environnement privé. |
| `STAGEENSA_DEMO_DOCUMENTS` | Répertoire privé vide à réutiliser ensuite comme `STAGEENSA_UPLOAD_DIR`. |

Depuis la racine du dépôt, sous PowerShell ou un shell POSIX, exécuter ces commandes avec les variables ci-dessus.

```sh
java scripts/demo/Launch.java target/stageensa.jar --charger-donnees-fictives
java scripts/demo/Launch.java target/stageensa.jar --verifier-donnees-fictives
```

Le premier mode applique les migrations, crée le jeu fictif, génère les PDF et vérifie le résultat. Le second mode contrôle les données et les PDF existants en lecture seule. Les contenus et scénarios sont déterministes. Les sels BCrypt et les noms techniques des pièces jointes sont générés par l’application à chaque exécution. Après un échec de chargement, créer une nouvelle cible de démonstration vierge pour rejouer le seed.

Le candidat 8.3 applique treize migrations. Sur un schéma vierge, lancer le seed avant le premier démarrage de l’application. Le vérificateur contrôle notamment 305 fichiers PDF et 23 PDF en base.

Pour démarrer l’application, utiliser le même schéma et le même dossier documentaire avec les variables du JAR autonome. Garder `STAGEENSA_MAIL_ENABLED=false` et `STAGEENSA_BOOTSTRAP_ENABLED=false`. Le contrôle navigateur des quatre rôles se lance avec `node scripts/demo/check-dashboards.cjs`, après installation des dépendances frontend. Renseigner `STAGEENSA_RECETTE_URL=http://127.0.0.1:8080/` et, si nécessaire, `BROWSER_EXECUTABLE` avec le chemin vers Chrome ou Edge.

### Avec Docker Compose

Utiliser un projet Docker distinct nommé `stageensa-demo` et un fichier privé `private/demo-compose.env` copié depuis `.env.example`. Y définir `MYSQL_DATABASE=stageensa_demo`, des identifiants dédiés et un port HTTP libre. Garder le bootstrap et la messagerie désactivés.

```sh
docker compose -p stageensa-demo --env-file private/demo-compose.env up -d --wait mysql
docker compose -p stageensa-demo --env-file private/demo-compose.env create --build app
```

Préparer un second fichier privé `private/demo-seed.env` avec les cinq variables du seed, l’URL `jdbc:mysql://mysql:3306/stageensa_demo` et `STAGEENSA_DEMO_DOCUMENTS=/var/lib/stageensa/documents`. Obtenir l’UUID avec la commande suivante. Le seed extrait le JAR de l’application Compose, ce qui permet d’utiliser une installation où Java et Maven sont fournis par Docker.

```sh
docker compose -p stageensa-demo --env-file private/demo-compose.env exec mysql sh -c 'MYSQL_PWD="$MYSQL_PASSWORD" mysql -u "$MYSQL_USER" "$MYSQL_DATABASE" -N -e "SELECT @@server_uuid"'
```

Depuis la racine du dépôt sous PowerShell.

```powershell
$demoApp = docker compose -p stageensa-demo --env-file private/demo-compose.env ps -a -q app
docker cp "${demoApp}:/app/stageensa.jar" private/demo-compose.jar
$seedImage = 'maven:3.9.11-eclipse-temurin-25@sha256:407c4423cec0cf2981055bc2c6c0dc211d9605b6669279b95997f2d1c7e91e2c'
docker run --rm --network stageensa-demo_private --user 10001:10001 --volumes-from $demoApp --env-file private/demo-seed.env --mount "type=bind,src=$($PWD.Path),dst=/work,readonly" -w /work --entrypoint java $seedImage scripts/demo/Launch.java private/demo-compose.jar --charger-donnees-fictives
```

Sous Linux et macOS avec un shell POSIX.

```sh
demo_app=$(docker compose -p stageensa-demo --env-file private/demo-compose.env ps -a -q app)
docker cp "$demo_app:/app/stageensa.jar" private/demo-compose.jar
seed_image=maven:3.9.11-eclipse-temurin-25@sha256:407c4423cec0cf2981055bc2c6c0dc211d9605b6669279b95997f2d1c7e91e2c
docker run --rm --network stageensa-demo_private --user 10001:10001 --volumes-from "$demo_app" --env-file private/demo-seed.env --mount "type=bind,src=$PWD,dst=/work,readonly" -w /work --entrypoint java "$seed_image" scripts/demo/Launch.java private/demo-compose.jar --charger-donnees-fictives
```

Une fois le seed terminé, démarrer le projet et ouvrir l’adresse HTTP définie dans son fichier d’environnement. Pour activer Mailpit, régler `STAGEENSA_MAIL_ENABLED=true` pour ce seul jeu fictif.

```sh
docker compose -p stageensa-demo --env-file private/demo-compose.env --profile demo up -d --no-build --wait
```

## Administration locale des filières et des coordinateurs

Exécuter le CLI depuis un terminal de confiance avec un JDK 25 et un JAR StageENSA. La migration V8 doit déjà avoir été validée sur la cible. Le CLI requiert les variables de processus `STAGEENSA_ADMIN_URL`, `STAGEENSA_ADMIN_USER`, `STAGEENSA_ADMIN_PASSWORD` et `STAGEENSA_ADMIN_TARGET`. La cible a la forme `schéma/port/UUID-serveur` et doit correspondre à MySQL. L’adresse JDBC doit être locale. Les identifiants SQL doivent appartenir à un opérateur autorisé. Le CLI saisit le mot de passe temporaire avec un terminal masqué. L’option d’environnement `STAGEENSA_ADMIN_PASSWORD_STDIN=1` accepte une ligne par une entrée standard privée pour l’automatisation.

```powershell
pwsh -File scripts/admin/stageensa-admin.ps1 -Jar target/stageensa.jar track-create SIR "Systèmes et réseaux" "Ouverture de la filière"
pwsh -File scripts/admin/stageensa-admin.ps1 -Jar target/stageensa.jar coordinator-create coord.sir@example.test Alaoui Nour "Nomination locale"
pwsh -File scripts/admin/stageensa-admin.ps1 -Jar target/stageensa.jar assign coord.sir@example.test SIR "Affectation initiale"
pwsh -File scripts/admin/stageensa-admin.ps1 -Jar target/stageensa.jar history
```

Autres commandes :

| Commande | Arguments |
|---|---|
| `track-update` | Code, nouveau libellé, motif |
| `disable` | E-mail du coordinateur, motif |
| `replace` | E-mail sortant, e-mail entrant, motif |
| `revoke` | E-mail du coordinateur, motif |

La création du compte le laisse inactif jusqu’à l’affectation. Le remplacement active l’entrant et désactive le sortant dans une seule transaction. Le dernier coordinateur actif d’une filière est protégé. La révision de session est incrémentée lors de la désactivation et de la révocation. Le journal conserve le compte, la filière si applicable, l’opérateur système, l’horodatage et le motif. L’affectation cible un compte sans filière ou déjà rattaché à la même filière. Pour un changement de filière, créer et affecter un nouveau compte afin de conserver les rattachements historiques.
## Extensions métier de la Phase 8.2

L’administration des filières et des coordinateurs se fait avec le CLI local présenté dans ce document. Les coordinateurs examinent les dossiers étudiants et les demandes de recrutement de leur filière dans l’espace Comptes. Les entreprises suivent leurs autorisations par filière et les décisions de publication de chaque offre.

Le seed peut être rejoué sur un schéma isolé `stageensa_demo_<suffixe>`. Le suffixe contient de 1 à 20 lettres minuscules ou chiffres. La procédure vérifie toujours l’UUID du serveur et l’absence de données dans la cible.

L’entreprise peut replanifier ou annuler un entretien, puis constater sa réalisation ou une absence après l’heure prévue. La convention validée peut être approuvée par ses trois parties sur le même PDF, ou suivre le circuit de dépôt signé manuellement. Les tableaux de bord coordinateur proposent des filtres par année et type de stage. Les exports CSV conservent leur filtre par année.

Avant le déploiement sur une base existante, vérifier V8 à V12 sur une copie, les empreintes documentaires et la restauration. Une sauvegarde et l’autorisation du propriétaire sont nécessaires pour migrer `stageensa_dev`.

## Résultats de recette et limites

La référence 8.3 `4f03ff5` a validé **84 exigences originales, six extensions et neuf essais de charge**. La recette couvre les quatre rôles, Playwright, MySQL, les exports, les PDF et les notifications. Le GO concerne la recette technique et fonctionnelle. L’évaluation académique relève de l’ENSA Khouribga. [Traçabilité](docs/design/REQUIREMENTS_TRACEABILITY.md) · [Rapport final](docs/reports/FINAL_ACCEPTANCE_REPORT.md)

Les archives JAR native et Docker de la phase 8.3 ont des SHA-256 différents. Les **347 entrées applicatives et de dépendances comparées** sont identiques.

- Une remise SMTP peut être répétée lorsque le relais accepte le message et que son acquittement se perd. Ce risque résiduel a été accepté pour la livraison lors de la recette 8.3.
- L’approbation électronique interne conserve le consentement et l’empreinte du PDF dans StageENSA. Elle est non certifiée.
- Les modèles de convention et de procès-verbal restent provisoires.

## Captures du jeu fictif

| Parcours | Captures |
|---|---|
| Accès et candidature | [Connexion](docs/screenshots/v1.0.0/connexion.png) · [Espace étudiant](docs/screenshots/v1.0.0/espace-etudiant.png) · [Catalogue des offres](docs/screenshots/v1.0.0/catalogue.png) |
| Recrutement et coordination | [Espace entreprise](docs/screenshots/v1.0.0/espace-entreprise.png) · [Entretiens](docs/screenshots/v1.0.0/gestion-entretiens.png) · [Autorisations par filière](docs/screenshots/v1.0.0/autorisations-par-filiere.png) · [Validation des étudiants](docs/screenshots/v1.0.0/validation-etudiants.png) |
| Encadrement et pilotage | [Espace enseignant](docs/screenshots/v1.0.0/espace-enseignant.png) · [Tableau de bord coordinateur](docs/screenshots/v1.0.0/tableau-coordinateur.png) |
| Documents et résultats | [Approbation électronique interne](docs/screenshots/v1.0.0/signature-electronique.png) · [Convention PDF](docs/screenshots/v1.0.0/convention-pdf.png) · [Soutenance](docs/screenshots/v1.0.0/soutenance-et-pv.png) · [Procès-verbal](docs/screenshots/v1.0.0/proces-verbal.png) |

## Auteurs

Projet académique de l’ENSA Khouribga. L’historique Git attribue les contributions enregistrées à Yassine. [Dépôt StageENSA](https://github.com/YSN-B13/StageENSA)
