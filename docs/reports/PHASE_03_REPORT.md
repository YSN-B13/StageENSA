# Phase 03 — Offres, candidatures et entretiens

## 1. Résumé exécutif

La Phase 3 étend le socle StageENSA aux offres, candidatures et entretiens. La confirmation crée une convention minimale dans la même transaction. La recette utilise des données fictives et des bases MySQL distinctes pour la suite automatisée et la démonstration.

## 2. Fonctionnalités implémentées

Création, modification, soumission, rejet et correction des offres. Validation par un coordinateur d’une filière ciblée, catalogue avec filtres combinables, clôture manuelle et automatique. Dépôt de deux PDF privés, suivi, examen, entretien, décision motivée, retrait et confirmation. Les noms et fichiers transmis sont conservés avec la candidature.

## 3. Décisions métier appliquées

- Q3 approuvée explicitement. Chaque acceptation a une échéance propre, initialement à sept jours calendaires à la même heure au Maroc. Une confirmation est permise avant l’instant d’échéance, qui marque le début de l’expiration. La confirmation annule les autres acceptations encore valides du même type et de la même année.
- Q4. Les acceptations dont le délai court et les confirmations occupent des places. La clôture pour capacité utilise les seules confirmations.
- Q5. La décision d’offre est globale, avec autorisation fondée sur les filières ciblées. Les vues de candidatures et leurs traces utilisent la filière de l’inscription historique.
- La durée de l’offre correspond à l’addition de mois calendaires à la date de début. Le catalogue inclut le jour de l’échéance au Maroc. Le refus de candidature suit la transition normative `ENTRETIEN → REFUSEE` de RG18.

## 4. Modifications SQL

`schema-v2.sql` crée les offres et leurs relations, les candidatures, les entretiens et les conventions minimales. La colonne générée de confirmation garantit en MySQL l’unicité étudiant/type/année. `schema-v3.sql` relie les trois composantes de l’inscription historique par une clé étrangère composite. Les migrations sont additives et ont été appliquées sur une base de recette Phase 2 et une base de démonstration vierge. Le comptage lors de la migration de recette Phase 2 est resté à 44 comptes.

## 5. Architecture et packages

`offers` et `applications` encapsulent les règles et les appels transactionnels. `conventions` contient la persistance minimale du brouillon. Les rôles, référentiels, notifications, outbox, audit et stockage PDF de Phase 2 sont réutilisés. Aucun changement de stack ni ajout de JAR.

## 6. Endpoints disponibles

- `/api/v1/offers` et `/api/v1/offers/{id}`, catalogue, détail, création, modification et suppression. Filtres de catalogue et entreprises publiées via `/api/v1/offers/companies`.
- `POST /api/v1/offers/{id}/{submit,correct,approve,reject,close}`.
- `/api/v1/applications`, liste et dépôt multipart. `GET /api/v1/applications/{id}` inclut l’entretien. Téléchargement sous `/api/v1/applications/{id}/documents/{cv,lettre}`.
- `POST /api/v1/applications/{id}/{review,interview,accept,reject,withdraw,confirm}`.

## 7. Interfaces et captures

Catalogue, détail de l’offre, candidature, suivi et confirmation pour l’étudiant. Création et gestion des offres, dossiers et entretiens pour l’entreprise. Validation, refus, candidatures de la filière et journal pour la coordination. Sur le WAR, le navigateur a affiché le catalogue filtré, le dossier confirmé avec son entretien et la convention, la liste des candidatures de l’entreprise, les offres et le journal de la coordination. Une candidature PFE a été envoyée depuis le formulaire avec ses deux PDF fictifs. Captures dans [docs/screenshots/phase-03](../screenshots/phase-03/).

## 8. Machines à états

Offre `BROUILLON → EN_ATTENTE → PUBLIEE → CLOTUREE`. Une offre `EN_ATTENTE` peut être refusée, puis remise en brouillon. Candidature `SOUMISE → EN_EXAMEN → ENTRETIEN → ACCEPTEE ou REFUSEE`. Retrait depuis les trois états actifs. Une acceptation conduit à `CONFIRMEE`, `ANNULEE` ou `EXPIREE` selon les contrôles métier.

## 9. Gestion des transactions

Les écritures candidatures prennent un verrou sur l’étudiant avant les verrous d’offres. La confirmation acquiert les offres concernées par identifiant croissant. Les comptages de réservations sont recalculés sous verrou et en `READ_COMMITTED`. Les actions de clôture et suppression verrouillent l’offre. La convention a une contrainte d’unicité et le rejeu renvoie son identifiant existant. Deux workers SMTP ne prennent pas simultanément le même lot persistant. Une coupure entre livraison et commit peut toujours entraîner un nouvel envoi SMTP.

## 10. Résultats des tests de concurrence

La première suite `test-mysql` a exécuté 14 tests avec zéro échec. Scénarios concurrents couverts par des appels transactionnels distincts sur MySQL. Doublon, plafond, dernière place, doubles confirmations, confirmation à la borne en concurrence avec l’expiration et dépôt en concurrence avec suppression. Les scénarios couvrent également le rejeu et le rollback sur insertion de convention refusée par la contrainte d’unicité.

## 11. Traçabilité F/RG

| Références | Vérification principale |
|---|---|
| F2.1–F2.4, RG3, RG7–RG12 | `OfferPolicyTest`, `validationCatalogAndPublishedFieldsFollowScope` |
| RG13–RG14 | Clôture de date et de capacité, refus de suppression et course avec le dépôt |
| F3.1–F3.5, RG15–RG21 | Corpus PDF fictif, propriétaire, inscription, transitions, refus, entretien et deux courses de dépôt |
| F3.6, F4.1 minimale, RG22–RG24 | Échéance exclusive, annulation limitée, réserve, confirmation et rollback |
| RG44–RG46, RG48 | Notification, audit, paramètres initiaux et refus de mutation en année archivée |

## 12. Résultats du build

Le build de référence Phase 2 a réussi avant modification. Le build final `scripts\antw.cmd verify test-mysql` a exécuté 18 tests Java isolés et 14 tests MySQL, avec zéro échec. `npm.cmd run typecheck`, `npm.cmd run lint`, les 2 tests frontend et `npm.cmd run build` ont réussi. L’Ant final a contrôlé les empreintes des 76 JAR et généré `dist/stageensa.war`.

L’inspection du WAR confirme la présence d’`index.html` et du bundle React et l’exclusion des profils de test, des fichiers locaux et des JAR de test ou fournis par le serveur. SHA-256 du WAR final et de ses deux copies déployées : `9f3c7993c1552baa2adfffc902437d5ee65f433b289f50eef80c4c33eb892688`. `git diff --check` termine avec succès. `git check-ignore` confirme l’exclusion des configurations et données de recette locales.

## 13. Résultats de la recette WildFly/MySQL

Deux bases MySQL 26.10.0 distinctes. `stageensa_test` pour JUnit et `stageensa_demo` pour la démonstration. Deux WildFly 41.0.1.Final démarrés sur les ports locaux 8600 et 8700 ont partagé la base de démonstration.

- HTTP vérifié de l’inscription entreprise à la convention brouillon. Une création d’offre avant validation donne 403. L’offre passe par refus motivé, correction, resoumission et publication. Le catalogue filtré retrouve l’offre. Les dossiers PDF sont transmis et le dossier d’un tiers est interdit (403).
- Le retrait et la notification d’entretien sont vérifiés. Sur les deux WildFly, deux acceptations sur une place ont abouti à un 200 et un 409. La candidature restante a été refusée. Le rejeu de confirmation sur le second WildFly a rendu le même `conventionId`. L’offre confirme une place et passe à `CLOTUREE`.
- Le script de démonstration a créé 30 étudiants, 10 entreprises, 25 offres et 60 candidatures dans le lot `p3a`. Le dépôt PFE du navigateur a ajouté une candidature au lot. Les messages restent dans le collecteur SMTP local pour les destinataires fictifs.
- MySQL confirme l’état `ENVOYEE` pour l’avis d’entretien de la candidature de bout en bout, ainsi que les états `CONFIRMEE`, `BROUILLON` et `CLOTUREE` pour la candidature, la convention et l’offre après les redéploiements.
- Après redémarrage de MySQL et des deux WildFly, les deux sondes ont renvoyé `UP` et les lectures HTTP ont retrouvé la candidature 1 au statut `CONFIRMEE` avec la convention 1.
- Pour éprouver l’expiration sur WildFly, la candidature fictive 103 a suivi le parcours jusqu’à `ACCEPTEE`. Seuls ses horodatages d’acceptation et d’échéance ont été antidatés sur la base de démonstration. Le job planifié l’a passée à `EXPIREE`, a fait passer le nombre de réservations de 1 à 0 et a produit deux événements d’outbox.
- Une échéance passée a été préparée pour l’offre fictive 52 sur la base de démonstration. Le job planifié l’a passée à `CLOTUREE` et a produit un seul événement d’outbox.

## 14. Régressions détectées et corrigées

Le socle Phase 2 et les 76 dépendances sont conservés. Le script de démonstration a été corrigé pour les guillemets reconnus par PowerShell. Il appelle l’API via CSRF et enregistre uniquement des comptes fictifs sur l’instance locale dédiée.

## 15. Risques et limites

Les modèles UML D1–D5 restent absents du dépôt accessible. La lecture des PDF vérifie la structure du document. Le schéma sauvegarde le rattachement historique, et les contrôles de filière, de rôle et de propriété ont été vérifiés en test. La livraison e-mail est une livraison SMTP locale et conserve les limites décrites à la section 9.

## 16. Critères de sortie

| Critère | Statut |
|---|---|
| Régression de référence Phase 2 | PASS |
| Migrations MySQL sur base vierge et existante | PASS |
| Transactions et concurrence sur MySQL | PASS |
| API, interfaces et concurrence inter-instance WildFly | PASS |
| Notifications SMTP locales et données de démonstration | PASS |
| Build final, captures et régression Java/React | PASS |
| Clôture et expiration planifiées sur WildFly et persistance après redéploiement final | PASS |

## 17. Préparation de la Phase 4

Le point d’entrée est la convention brouillon liée à une candidature confirmée. Le dossier, les signatures, le PDF de convention, les avenants et l’encadrement relèvent de la Phase 4 après validation humaine.

Commits proposés

- `feat: ajouter les offres et leur validation par filière`
- `feat: traiter les candidatures et créer la convention à la confirmation`
- `feat: intégrer les parcours de recrutement dans React`
- `test: vérifier les invariants et documenter la recette de phase 3`
