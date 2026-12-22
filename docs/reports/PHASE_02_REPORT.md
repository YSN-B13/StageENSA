# Phase 02 — Socle applicatif, comptes et sécurité

## 1. Résumé exécutif

Le Module 1 a été implémenté et vérifié sur WildFly 41.0.1.Final, MySQL 26.10.0 et React. Le dépôt contenait des modifications Phase 1 et Phase 2 antérieures à la session. Elles ont servi de base à l’incrément. Le déploiement de recette a utilisé une instance isolée et des données fictives.

## 2. Migration du workflow Antigravity vers Codex

Le skill local est visible dans le catalogue Codex de la session et a été lu depuis `.agents/skills/stageensa-engineering/SKILL.md`. Les références actives d’AGENTS.md, du PRD et de la vision ont été adaptées. Les commandes Ant, la revue du diff et les tests exécutés constituent les preuves du workflow inspiré de PStack. Les rapports historiques ont été conservés.

## 3. Périmètre effectivement réalisé

Inscription étudiant et entreprise, création des enseignants, authentification session, profils, CV, décisions entreprise, activation, désactivation, référentiels, paramètres, journal et notifications. Les offres, candidatures, conventions et soutenances relèvent des phases suivantes.

## 4. Architecture implémentée

Monolithe modulaire Spring Boot 3.5.16. Les couches REST délèguent aux services transactionnels et aux repositories JPA. Les services utilisent une horloge injectable. Le WAR embarque les fichiers statiques React/Vite, l’application conserve le contexte `/stageensa` et WildFly fournit le conteneur Servlet. La configuration conserve `spring.jta.enabled=false`.

## 5. Fichiers créés et modifiés

- Backend dans `backend/src/main/java/ma/ensa/stageensa/`, test `AccountsIntegrationTest.java`, configuration de déploiement et profils dans `backend/src/{main,test}/resources/`.
- SQL dans `database/schema-v1.sql`, `database/seed-referentials.sql` et `database/inspect-phase0-probe.sql`.
- Interface, scripts, build et lockfile npm dans `frontend/`. Packaging et tests dans `build.xml`.
- Documentation de démarrage dans `README.md` et configuration d’exemple dans `config/stageensa-local.properties.example`.

## 6. Dépendances

Jackson 2.21.9 était présent au démarrage et son maintien a été autorisé. PDFBox 3.0.7, PDFBox IO et FontBox assurent la lecture structurelle des CV. Le fournisseur Angus Mail séparé remplace le JAR combiné de même version afin d’éviter le recouvrement avec Jakarta Mail API. Les empreintes SHA-1 publiées et SHA-256 calculées figurent séparément au manifeste. Le test H2 est réservé à la suite isolée. Le scan OSV initial de ce travail a retourné les avis Spring MVC, Spring Web et Log4j déjà documentés concernant les vues serveur, les fragments SSE et les MapMessage JSON.

## 7. Schéma de données

`compte` contient un rôle unique et un e-mail unique. Les profils sont rattachés aux comptes, les années et filières aux inscriptions historiques. Le schéma contient aussi les compétences, paramètres, notifications, outbox et historiques. Les scripts sont additifs. L’instance de vérification MySQL isolée a confirmé `26.10.0`, `stageensa_test` et l’application des scripts. Sur la base de développement, `SELECT 1 FROM stageensa_dev.phase0_health_probe LIMIT 1` confirme l’absence de la table héritée (1146). Aucun fichier UML D1–D5 n’a été trouvé dans le dépôt pendant l’inventaire.

## 8. Fonctionnalités implémentées

Le premier coordinateur est initialisé par configuration externe et sa création est transactionnelle. Un étudiant ne peut s’inscrire que pour une année active et ouverte. Les deux issues d’une demande d’entreprise sont historisées et produisent une notification interne et un évènement d’outbox dans la transaction de décision. L’inscription entreprise permet la connexion dès l’état EN_ATTENTE.

## 9. Endpoints REST

| Domaine | Routes, préfixe `/api/v1` |
|---|---|
| Santé | `GET /health` |
| Session | `GET /auth/csrf`, `GET /auth/me`, `POST /auth/login`, `POST /auth/logout` |
| Inscriptions | `POST /auth/register/student`, `POST /auth/register/company` |
| Coordination | `GET /accounts`, `GET /accounts/{students,companies,teachers}`, `POST /accounts/teachers`, `POST /accounts/{compteId}/{activate,deactivate,approve,reject}` |
| Profil et CV | `PUT /profile/me`, `POST /profile/me/cv`, `GET /profile/students/{id}/cv` |
| Transversal | `GET /referentials/{filieres,academic-years,competences}`, `GET /notifications`, `GET /notifications/unread-count`, `POST /notifications/{id}/read`, `GET /audit`, `GET /parameters`, `PUT /parameters/{cle}` |

## 10. Interfaces et captures d’écran

Écrans publics, espace authentifié, profils, CV, notifications, gestion coordinateur et journal. Les listes sont paginées et les actions sont reliées aux API. Les vues utilisent les données réelles du compte.

Recette navigateur sur le WAR actif. Inscription étudiant, connexion, modification des compétences, dépôt du CV et déconnexion. Profil enseignant chargé. Entreprise validée, notification marquée lue. Table des entreprises et journal consultés par le coordinateur. À 390 px, la page de connexion occupe 390 px sans débordement horizontal. Captures dans [docs/screenshots/phase-02](../screenshots/phase-02/).

## 11. Sécurité

BCrypt, protection CSRF par session avec renouvellement de l’identifiant à la connexion, filtre d’accès par rôle, restriction par filière pour les étudiants, restriction par propriétaire des notifications et des CV. Le téléchargement du CV est une pièce jointe privée. Les coordonnées de la base, les propriétés de bootstrap et les fichiers de test locaux sont hors WAR. Le dépôt de CV vérifie le nom, la taille, la structure PDF et le chemin privé. Le secret du premier coordinateur doit être retiré de la configuration après le bootstrap.

## 12. Matrice de traçabilité F/RG

| Référence | Implémentation | Preuve attendue |
|---|---|---|
| F1.1, RG1, RG2, RG4 | AccountService, Compte, InscriptionUniversitaire | Suite JUnit sur inscription, unicité, BCrypt, validation et rôle |
| F1.2, F1.6, RG3, RG44, RG45 | AccountService, AuditService, NotificationService | Connexion entreprise en attente, décision, motif, notification et journal |
| F1.3, RG2, RG6 | AccountController, SecurityConfig | Création enseignant et rejet hors rôle |
| F1.4, F1.7, RG5, RG6 | AuthController, SecurityConfig, AccountService | Fixation de session, CSRF, rejet hors filière, invalidation |
| F1.5, RG6 | ProfileController, ProfileService, PdfStorageService | Profil propre, PDF invalide ou valide, téléchargement tiers refusé |
| RG46, RG48 | ParametreService, ReferentialService | Paramètres bornés, historisés et inscription sur année archivée refusée |

Le test de publication de RG3 dépend de la Phase 3. Le test de suppression liée à une candidature ou convention dépend de l’existence de ces ressources.

## 13. Commandes exécutées

- Référence initiale `scripts\antw.cmd verify`. Échec du PowerShell imbriqué sur Get-FileHash.
- `pwsh -NoProfile -File scripts/fetch-dependencies.ps1 -VerifyOnly`, puis `scripts\antw.cmd compile` lors de la stabilisation.
- `npm.cmd ci`, `npm.cmd run typecheck`, `npm.cmd run lint`, `npm.cmd test`, `npm.cmd run build`, `npm.cmd audit` et `npm.cmd audit --omit=dev`.
- MySQL `SELECT VERSION(), @@version_comment, DATABASE()` et application des scripts sur l’instance dédiée.
- `scripts\antw.cmd verify test-mysql`, puis `scripts\antw.cmd test test-mysql` après ajout de la vérification du bootstrap et du rollback transactionnel.
- Inspection ZIP du WAR, analyse OSV du manifeste et contrôle des classes compile/runtime.

## 14. Résultats des tests

Le premier passage JUnit enrichi a identifié un retour HTTP 400 reçu avant le contrôle du rôle sur la création d’enseignant. L’autorisation est désormais appliquée dans la chaîne de filtres avant la validation du DTO. Le passage suivant a réussi sur H2 et MySQL. Le bootstrap a créé un compte sur la base H2 neuve et conservé le compte déjà présent sur MySQL.

Résultat final d’Ant. 8 tests sous le profil isolé `test`, 6 scénarios sous `mysql-test`, zéro échec. La suite MySQL a vérifié une écriture effectivement envoyée puis annulée par rollback dans une transaction JPA distincte. Rapports JUnit dans `build/test-reports/` et `build/mysql-test-reports/`.

Le build frontend reproductible a réussi après `npm.cmd ci`. TypeScript, ESLint et 2 tests Node passent. Après correction de Vite 7.3.8 et typescript-eslint 8.76.0, l’audit npm complet retourne zéro vulnérabilité.

## 15. Résultats du déploiement

WildFly 41.0.1.Final démarre avec Oracle JDK 25.0.5 et le profil MySQL. Le journal confirme le déploiement et le remplacement de `stageensa.war`. Le WAR compilé et sa copie déployée présentent le SHA-256 `16ef62911099f59f10655e2bb0cf7d6837028810b220bf8e6823c36c8bae5541`. La sonde renvoie HTTP 200 et `{"status":"UP"}` sous `http://127.0.0.1:8500/stageensa/api/v1/health`. Le collecteur SMTP de recette n’accepte que les destinataires `example.test`.

- Les connexions des quatre rôles réussissent par HTTP. La création d’enseignant, l’approbation d’entreprise, la liste des comptes et la notification associée répondent comme prévu.
- L’accès étudiant à la liste des comptes répond 403. La désactivation d’un enseignant invalide sa session, qui répond ensuite 401. Le compte étudiant créé dans le navigateur est encore accessible après redéploiement.
- Sur HTTPS local, `JSESSIONID` porte `HttpOnly`, `Secure` et `SameSite=Lax`.
- Le collecteur SMTP a reçu l’avis d’approbation et son outbox MySQL est à `ENVOYEE`.
- Après refus volontaire par le collecteur SMTP d’un autre destinataire fictif, MySQL conserve la décision `REFUSEE`, une notification interne et une tentative dans l’outbox.
- La réactivation d’un enseignant répond 200 et la modification du paramètre CV à une taille fractionnaire répond 400.

## 16. Problèmes rencontrés et corrections

PowerShell 7 est configurable dans Ant. Les permissions du sandbox peuvent perturber la lecture ZIP du JDK sur Windows et l’accès réseau pour npm. Le scan technique a trouvé 149 classes Jakarta Mail en double dans les JAR initiaux. Le fournisseur séparé de même version a été téléchargé et vérifié. L’inspection finale de 30 267 classes compile/runtime n’a trouvé aucun doublon. Le WAR contient `index.html` et les assets, tandis que les JAR de test, l’API Servlet fournie et les configurations locales sont absents. Le contrôle Git a confirmé l’exclusion des configurations de recette, des dépendances téléchargées et du WAR.

Le premier démarrage WildFly isolé a repris une déclaration de déploiement JDBC dont le contenu n’était pas dans la nouvelle instance. La déclaration et sa datasource ont été retirées de la seule copie de configuration utilisée pour la recette. Le scanner a conservé l’horodatage du WAR sur le marqueur du redéploiement. Le journal WildFly, la comparaison SHA-256 et les opérations HTTP ont confirmé le remplacement.

## 17. Risques et blocages résiduels

SMTP peut accepter un message avant l’enregistrement du statut en base, avec répétition possible après interruption. Les tests ont couvert les contrôles fonctionnels et le rollback. Un scénario de décisions administratives concurrentes avec plusieurs instances WildFly reste à exécuter. La portée multi-filières des futurs modules reste recensée dans la conception. La dernière année d’étude est dérivée de la cinquième année, conformément à la plage 1–5 du schéma. Le bootstrap sur MySQL de recette a été vérifié avec un coordinateur existant, la création sur base vierge a été vérifiée dans la suite H2.

## 18. Critères de sortie

| Critère | Statut |
|---|---|
| Dépôt du schéma et référentiels sur MySQL 26.10.0 | PASS |
| Fonctionnalités F1.1–F1.7 et partie Phase 2 des règles RG1–RG6 | PASS |
| Authentification et autorisations sur WildFly | PASS |
| Audit, notifications et preuve SMTP | PASS |
| Validation du CV et garde sur année archivée | PASS |
| Build final Ant et frontend | PASS |
| WAR, navigation et captures réelles | PASS |
| Contrôle des dépendances et traitement des avis applicables à la Phase 2 | PASS |
| Contrôle de l’ancienne table de sonde dans la base de développement | PASS, table absente |

## 19. Préparation de la Phase 3

La prochaine porte porte sur le catalogue d’offres, le traitement des candidatures et la confirmation atomique. La mise en œuvre attend une autorisation explicite et les arbitrages applicables sur les transitions et la portée multi-filières.

Messages proposés pour les commits de Phase 2

- `docs: adapter le workflow StageENSA à Codex`
- `feat: livrer les comptes, les profils et la sécurité de la phase 2`
- `feat: intégrer les espaces React au WAR StageENSA`
- `test: vérifier les parcours des comptes sur MySQL et WildFly`
