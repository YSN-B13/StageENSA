# Nettoyage final de StageENSA

## Périmètre

Le dépôt actif utilise Java 25, Spring Boot 3.5.16, Tomcat embarqué, Maven Wrapper 3.9.11, React, Vite, MySQL 26.10.0 et Flyway. Docker Compose assemble et démarre ce même runtime. La référence de recette autonome est `7088f3d`. La refonte des quatre espaces utilisateur et ses preuves ont été sauvegardées dans `e66efa8` avant le nettoyage. Le tag local `legacy-wildfly-v7` pointe sur `950339e`.

## Suppressions et consolidations

| Fichier ou groupe | Traitement et raison |
|---|---|
| `build.xml`, `scripts/antw.cmd`, `scripts/fetch-dependencies.ps1`, `dependencies.lock.tsv`, `backend/src/main/webapp/WEB-INF/jboss-deployment-structure.xml` | Déjà retirés du dépôt actif par la migration. Inventaire vérifié sur le tag historique et dans l’arbre courant. |
| `scripts/install-stageensa-schema.ps1` | Retiré. Il appliquait les migrations manuellement sans maintenir l’historique Flyway. |
| `database/init-dev.sql` | Retiré. La création d’un schéma dédié figure dans le README et Compose initialise le sien. |
| `database/inspect-phase0-probe.sql` | Retiré. Il visait une table de sonde du prototype. La sonde active est `/actuator/health`. |
| `build/classes`, `build/test-classes`, `lib` | Classes et dépendances générées par l’ancien build retirées localement. |
| Ancien `dist` | Répertoire déplacé dans l’archive locale ignorée par Git avec les WAR, archives de livraison et empreintes qu’il contenait. |
| Notes de prototypage | Rapports 0, 0.1 et 1, plan initial de phase 2 et backlog technique déplacés dans [les archives](docs/archive/README.md). Les rapports de recette et captures restent disponibles. |

Les scripts de peuplement, d’export CSV et de révocation acceptent l’URL à la racine et conservent la compatibilité avec le préfixe `/stageensa`. Le script navigateur et les tests Java écrivent désormais leurs fichiers de travail dans les répertoires ignorés `output/` et `target/`. Le README et les documents actifs décrivent les commandes Maven et Compose et la reprise d’une base v7 sur une copie.

## Audit des sources et des dépendances

- Java. Les 115 fichiers de production ont été recensés par package. Les classes à faible nombre de références ont été rapprochées des annotations Spring et JPA. Les jobs planifiés, les entités, la sonde et la commande de reprise v7 ont un point d’entrée effectif. Deux imports `BigDecimal` inutilisés ont été supprimés.
- Frontend. Le contrôle TypeScript avec `--noUnusedLocals --noUnusedParameters` et la revue des points d’entrée React et Playwright ont motivé la conservation des composants et des dépendances déclarées.
- Dépendances. Aucune dépendance Maven ou npm directe n’a été supprimée. Le passage de Vitest de `4.1.2` à `4.1.12` vise les deux avis modérés signalés par npm sur `@vitest/mocker`. La résolution du lockfile ne change que Vitest et ses sept paquets internes.
- Confidentialité. Les contrôles par chemins Git et signatures usuelles n’ont repéré aucun fichier privé suivi. Les règles Git et Docker excluent la configuration locale, les clés et les certificats privés, les caches et les répertoires de travail. Les PDF de preuve et le PDF fictif du scénario sont conservés.

## Arborescence utile à la livraison

```text
StageENSA/
├── .agents/skills/
├── .mvn/wrapper/
├── backend/src/{main,test}/
├── frontend/{src,test}/
├── config/
├── docs/{adr,archive,design,reports,screenshots}/
├── scripts/
├── Dockerfile
├── docker-compose.yml
├── pom.xml, mvnw, mvnw.cmd
└── README.md, CHANGELOG.md, CLEANUP_REPORT.md
```

L’arbre autonome `7088f3d` contenait 207 fichiers suivis pour 1 439 367 octets de blobs. La sauvegarde UI `e66efa8` contenait 485 fichiers pour 12 237 475 octets, avec les captures et les skills fournis. Le nettoyage ramène cet arbre à 484 fichiers, soit environ 12,24 Mo de blobs. La mesure exclut les fichiers ignorés et les métadonnées Git.

## Vérifications

Les 84 lignes PASS de la [matrice](docs/design/REQUIREMENTS_TRACEABILITY.md) sont celles de la [recette académique](docs/reports/FINAL_ACCEPTANCE_REPORT.md). Le tableau ci-dessous indique les régressions effectivement rejouées pendant le nettoyage.

| Contrôle | Statut | Résultat |
|---|---|---|
| `.\mvnw.cmd clean verify` | PASS | 27 tests Surefire réussis, 16 cas réservés au profil MySQL. |
| `.\mvnw.cmd -Pmysql-integration verify` | PASS | 33 cas Failsafe réussis en une exécution sur `stageensa_test` vierge. Stage hors PFE, PFE avec PV versionné, notifications, concurrence et archives. |
| `.\mvnw.cmd dependency:tree` et inspection du JAR | PASS | Tomcat, React, les huit migrations, Flyway, Connector/J et PDFBox sont présents. H2, JUnit, Mockito et les JAR de test vérifiés sont absents. |
| `npm.cmd --prefix frontend run lint`, `run typecheck`, `test`, `run build` | PASS | ESLint, TypeScript, Vite et les trois tests Vitest 4.1.12. |
| `npm.cmd --prefix frontend audit` | PASS | Aucun avis signalé sur le lockfile corrigé. |
| `node scripts/verify-stageensa-ui.cjs` et `node scripts/verify-stageensa-visual.cjs` | PASS | Quatre rôles sous Edge, accès clavier, quatre largeurs pour le visuel, CV envoyé puis retéléchargé et exports CSV. 8 captures de parcours et 42 captures visuelles générées hors Git. |
| `java -jar target/stageensa.jar` | PASS | MySQL vierge, huit migrations appliquées, 35 tables métier, schéma validé par Hibernate et Actuator UP. |
| Reprise v7 | PASS | Comparaison des 35 tables, baseline version 7, redémarrage du JAR et rejeu des quatre rôles sur une copie contenant 46 étudiants et 78 candidatures. |
| `docker compose --profile demo up --build -d --wait` avec projet isolé | PASS | Trois services sains. Après redémarrage de MySQL et reconstruction avec le lockfile final, les 30 étudiants, 10 entreprises, 25 offres, 60 candidatures et 120 empreintes PDF étaient identiques. Mailpit a reçu 79 messages fictifs au point de contrôle. |

Les commandes Maven ont utilisé `-o -B -ntp` et le cache local indiqué par `-Dmaven.repo.local`. Les journaux sont dans `.phase03-local/cleanup-20261224/`. L’installation avec npm 10.9.9 a validé le lockfile résolu avec npm 11 après une erreur du résolveur npm 10. Le registre signale la dépréciation d’ESLint 9.39.1. La migration V5 émet des avertissements sur des paramètres déjà présents, puis Flyway termine les huit migrations. Flyway 11.7.2 avertit que MySQL 26.10 dépasse les versions déclarées testées par cette version du moteur de migration. Les démarrages MySQL réalisés ici ont réussi.

### JAR exécutable

[stageensa.jar](target/stageensa.jar) · 71 273 353 octets
SHA-256 `2628b55daae57b622d94b7f15665fce3e4e87a118524599174c0d864af663b37` · [Fichier d’empreinte](target/stageensa.jar.sha256)

## Démarrage

```powershell
.\mvnw.cmd clean verify
java -jar target/stageensa.jar
docker compose --profile demo up --build -d --wait
```

Le JAR exige les variables MySQL et le répertoire privé décrits dans le [README](README.md). Compose charge les variables du fichier d’environnement local. Les validations utilisent des schémas et volumes dédiés. Les migrations, les sauvegardes et les documents d’origine sont conservés.

## Consolidation et livraison académique

`main` pointe sur `ab58ef4`, ancêtre de la branche de livraison. Une avance rapide locale est possible après validation. Le tag local `v1.0.0` est réservé à la validation humaine de la livraison. L’acceptation académique relève du binôme et de l’évaluateur. Les UML et le rapport technique académique relèvent de cette remise. Les modèles PDF générés restent provisoires.
