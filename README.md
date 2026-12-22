# StageENSA

Plateforme de gestion des stages et PFE de l’ENSA Khouribga. Le parcours couvre les offres, les candidatures, les conventions, le suivi des stages, les soutenances et les exports.

La version 1.0.0 reste au stade Release Candidate. Le [rapport de préparation à la livraison](docs/reports/FINAL_RELEASE_REPORT.md) indique le binaire vérifié et les critères encore ouverts.

## Prérequis

- Oracle JDK 25.0.5, Apache Ant 1.10.17 via `scripts\antw.cmd` et PowerShell 7 via `pwsh`.
- WildFly 41.0.1.Final et MySQL Community Server 26.10.0.
- Node.js 22.23.3 et npm 10.9.9. Le frontend React et TypeScript est servi depuis le WAR, sous `/stageensa/`.

## Préparer le projet

```powershell
pwsh -NoProfile -File scripts/fetch-dependencies.ps1
Push-Location frontend
npm.cmd ci
npm.cmd run typecheck
npm.cmd run lint
npm.cmd test
npm.cmd run build
Pop-Location
scripts\antw.cmd verify
```

Le manifeste Java verrouille les versions et les empreintes. `verify` exécute les tests JUnit isolés et construit `dist/stageensa.war`. Il utilise le résultat du build frontend déjà présent. Les JAR de test et les API fournies par WildFly restent hors du WAR. La cible `verify-deps` vérifie les dépendances locales.

## Préparer MySQL

1. Sur la base de développement, créer `stageensa_dev` avec `database/init-dev.sql` en utilisant un compte administrateur autorisé. Créer un utilisateur applicatif propre à la base.
2. Dans le client MySQL, sélectionner explicitement `stageensa_dev` et contrôler `SELECT DATABASE(), VERSION();`. Depuis la racine du projet, appliquer avec `SOURCE` les fichiers `database/schema-v1.sql`, `database/seed-referentials.sql`, puis `database/schema-v2.sql` à `database/schema-v7.sql` dans l’ordre. Sur une base déjà au schéma v6, faire une sauvegarde puis appliquer seulement `schema-v7.sql`. Les migrations SQL s’appliquent une seule fois.
3. Copier `config/stageensa-local.properties.example` vers un fichier local privé. Choisir explicitement le profil `mysql` et renseigner le JDBC, les identifiants et le chemin privé des CV. Définir `STAGEENSA_CONFIG_FILE` dans l’environnement de WildFly vers ce fichier, avec un chemin absolu à barres obliques.
4. Pour créer le premier coordinateur, activer temporairement `stageensa.bootstrap.enabled=true` et compléter les champs commentés dans le fichier exemple. Utiliser un mot de passe unique de 12 caractères minimum, limité à 72 octets en UTF-8. Le bootstrap exige une filière active, fonctionne au démarrage et ne recrée aucun coordinateur dès qu’un compte de ce rôle existe. Retirer les propriétés de bootstrap après le premier démarrage réussi.

Hibernate valide le schéma existant. Pour la sonde héritée de la phase 0, le contrôle en lecture seule dans `database/inspect-phase0-probe.sql` permet de confirmer la base et la présence de la table avant de soumettre sa suppression ciblée à autorisation.

## Déployer sur WildFly

Copier `build.properties.example` vers `build.properties` et renseigner `wildfly.home`. Après le build frontend, exécuter `scripts\antw.cmd deploy` avec l’instance locale configurée. Ouvrir [StageENSA](http://localhost:8080/stageensa/) et vérifier [la sonde de santé](http://localhost:8080/stageensa/api/v1/health). L’application exige MySQL et utilise le gestionnaire de transactions JPA local.

Pour un serveur de développement Vite, utiliser `npm.cmd run dev` depuis `frontend` et ouvrir `http://localhost:5173/stageensa/`. Le proxy transmet les routes API vers WildFly sur `localhost:8080`.

## Vérifier les intégrations

Le lockfile frontend installe Playwright avec `npm.cmd ci`. Lancer `npm.cmd exec playwright install chromium` depuis `frontend` pour installer Chromium, ou renseigner `BROWSER_EXECUTABLE` avec le chemin d’un Chrome local.

Pour la recette CSV, restaurer la base fictive et les documents sur une copie dédiée `stageensa_rc_multifiliere`. Le script `scripts/prepare-stageensa-multitrack-fixture.ps1` prépare la répartition des inscriptions et le deuxième coordinateur. Fournir son empreinte BCrypt via un fichier privé. Après déploiement sur cette copie, `scripts/verify-stageensa-csv.ps1` compare les exports à MySQL au moyen de deux comptes coordinateurs et des trois autres rôles de recette, transmis en `PSCredential`.

Sur une base MySQL StageENSA déjà créée et vide, `scripts/install-stageensa-schema.ps1` applique la chaîne complète. Le fichier d’options MySQL reste local et privé. Le script contrôle le nom et l’état vide du schéma avant la première instruction.

```powershell
pwsh -File scripts/install-stageensa-schema.ps1 -Mysql 'C:/Program Files/MySQL/MySQL Server 26.10/bin/mysql.exe' -ClientOptions 'C:/chemin/prive/mysql-client.ini' -Database stageensa_dev
```

Pour une démonstration, utiliser [le scénario de recette](docs/DEMO_SCENARIO.md). Conserver séparément la sauvegarde SQL et le répertoire des documents privés.

- **MySQL**. Créer `stageensa_test` sur une instance de test, avec son propre compte. Appliquer le même schéma et les mêmes référentiels à cette base. Renseigner `STAGEENSA_TEST_DB_URL`, `STAGEENSA_TEST_DB_USER` et `STAGEENSA_TEST_DB_PASSWORD`, puis lancer `scripts\antw.cmd test-mysql`. Les rapports sont dans `build/mysql-test-reports/`.
- **Démonstration**. Sur une base dédiée et un WildFly local, initialiser un coordinateur pour la filière voulue. Lancer `scripts/seed-recruitment-demo.ps1` avec l’URL locale, l’e-mail de ce coordinateur, ses identifiants et le mot de passe fictif en `SecureString`, un identifiant de lot inédit et le chemin d’un PDF fictif. Le script utilise les API pour créer 30 étudiants, 10 entreprises, 25 offres publiées et 60 candidatures.
- **SMTP**. Pour une recette locale, faire écouter Mailpit sur le port SMTP 1025, définir `STAGEENSA_MAIL_ENABLED=true` dans la configuration de test et utiliser des adresses fictives. Vérifier qu’une validation ou un refus crée une notification interne et un message dans Mailpit. L’outbox préserve la décision si SMTP est indisponible. SMTP peut accepter un envoi avant que le statut soit enregistré en base et entraîner une répétition après redémarrage.
- **Pipeline local**. `scripts\antw.cmd clean`, `verify-deps`, `compile`, `test`, `war`, `deploy` et `verify` restent disponibles.
- **Navigateur**. Avec Playwright et Chromium disponibles localement, lancer `node scripts/verify-stageensa-ui.cjs` sur une instance locale de recette. Renseigner `STAGEENSA_RECETTE_URL`, `STAGEENSA_UI_PDF` et les variables `STAGEENSA_UI_<RÔLE>_EMAIL` et `STAGEENSA_UI_<RÔLE>_PASSWORD` pour les quatre rôles dans le processus courant. Le jeu fictif doit inclure un étudiant avec une convention, au moins deux pages d’offres, une offre de première page avec compétences et une année archivée. Le test remplace le CV du compte fictif. `PLAYWRIGHT_MODULE` et `BROWSER_EXECUTABLE` permettent d’utiliser des outils déjà installés. Les captures sont écrites dans `docs/screenshots/phase-06-01/` ou dans le répertoire indiqué par `STAGEENSA_SCREENSHOTS`.

## Tester une convention

Confirmer une candidature depuis le compte étudiant. Dans **Conventions**, l’entreprise propriétaire crée un tuteur, renseigne le dossier et le soumet. Le coordinateur de la filière valide le dossier, affecte un enseignant actif et enregistre la signature après le dépôt du PDF signé par l’étudiant ou l’entreprise. Utiliser exclusivement un document fictif en recette. La validation et l’enregistrement de la signature exigent une date antérieure au début du stage.

Le tableau de suivi s’ouvre depuis la convention signée. Les dépôts de rapport suivent les dates du stage. L’étudiant peut lire les commentaires et l’évaluation. L’enseignant affecté et l’entreprise peuvent commenter. L’entreprise consigne l’évaluation du tuteur après la fin du stage. Pour un stage hors PFE, la moyenne du tuteur produit le résultat final selon le seuil applicable à cette convention.

## Organiser une soutenance

Dans **Soutenances**, le coordinateur crée une salle. L’étudiant dépose son rapport final depuis sa convention PFE signée. Depuis ce même dossier, le coordinateur choisit un créneau après la fin du stage et trois jurés, dont l’encadrant. Chaque juré dépose sa note après la soutenance. Lorsque les trois notes et l’évaluation du tuteur sont disponibles, le coordinateur valide le PV. Une correction motivée acceptée produit une version révisée.

La vue d’ensemble du coordinateur filtre les statistiques et les exports par année. Pour habiliter la clôture globale d’une année, renseigner localement `stageensa.archive.coordinator-email` avec l’adresse d’un coordinateur actif. Sans ce paramètre, la clôture est indisponible. Les années clôturées restent consultables dans les statistiques et exports.

## Références

- [Vision produit](PRODUCT_VISION.md) et [PRD](PRD.md)
- [Contrats API](docs/design/API_CONTRACT.md) et [ADR architecture](docs/adr/ADR-001-architecture-and-build.md)
- [Workflow Codex](AGENTS.md), [rapport Phase 2](docs/reports/PHASE_02_REPORT.md) et [rapport Phase 3](docs/reports/PHASE_03_REPORT.md)
- [Rapport Phase 4](docs/reports/PHASE_04_REPORT.md) et [PDF de convention fictive](docs/screenshots/phase-04/convention-demonstration.pdf)
- [Rapport Phase 5](docs/reports/PHASE_05_REPORT.md) et [PV de soutenance fictif](docs/screenshots/phase-05/pv-demonstration.pdf)
- [Rapport Phase 6](docs/reports/PHASE_06_REPORT.md) et [recette finale](docs/reports/FINAL_ACCEPTANCE_REPORT.md)
- [Rapport Phase 6.1 et preuves RC1](docs/reports/PHASE_06_01_REPORT.md)
