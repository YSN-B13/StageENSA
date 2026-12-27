# Phase 8.1 — Recette intensive et audit métier

## Verdict et périmètre

**NO-GO.** Le défaut de décision concurrente en entreprise est corrigé. Les paliers de 50 et 100 sessions dépassent les seuils de lecture retenus. Les 84 exigences académiques ont été réévaluées, avec 80 PASS et 4 PARTIAL. Les parcours métier intégralement pilotés dans le navigateur et plusieurs preuves transversales restent partiels.

Référence `1566359`, MySQL 26.10.0, Java 25.0.5, Node 22.23.3. Les mutations ont visé MySQL `127.0.0.1:34382/stageensa_demo` ou `stageensa_test`. Le JAR de recette écoute en boucle locale sur 38081. Le projet Compose utilise le nom `stageensa-phase81` et les ports 38082 et 38083.

Le PDF normatif, le PRD, les décisions Q3–Q13, le contrat REST, le modèle de sécurité et le rapport 8.0 ont été confrontés aux services et aux tests. Le rapport historique conserve ses résultats propres. Les statuts ci-dessous reposent sur les preuves de cette phase.

## Milieu de recette et preuves

- Maven Wrapper exécuté sur une copie de la révision, avec cache Maven existant et `-Dfrontend.skip=true -Pmysql-integration clean verify`. Surefire a exécuté 27 tests, avec 16 scénarios reportés au profil d’intégration. Failsafe a exécuté 33 tests MySQL, tous réussis. Les deux essais initiaux dans le dossier de travail ont échoué sur un verrou Windows du JAR. La copie privée a permis une nouvelle exécution sans toucher au processus principal. Journal `private/phase81-maven-private.log`.
- Après la correction, le test ciblé MySQL et le conditionnement du JAR ont réussi. Une nouvelle exécution Surefire a validé les 27 tests hors profil MySQL. Une tentative de conditionnement suivante a échoué faute d’espace disque. Le JAR déjà produit a servi au rejeu HTTP. Les objectifs `failsafe:integration-test failsafe:verify` ont ensuite validé les 34 tests MySQL, dont la nouvelle régression. Journaux `private/phase81-fixed-verify.log` et `private/phase81-fixed-failsafe.log`.
- **P** · Seed et contrôle SQL/PDF de la Phase 8.0 rejoués sur MySQL isolé. Huit migrations, 53 clés étrangères et 328 PDF lisibles. Journal `private/phase81-seed.log`.
- **P20** · [pdf-limit.mjs](../../scripts/qa/phase81/pdf-limit.mjs) a créé un dossier PFE neuf sur Compose. Le JAR refuse 20 971 521 octets sans renseigner le rapport et accepte 20 971 520 octets. Le téléchargement étudiant restitue les mêmes octets, le téléchargement par l’entreprise est refusé, et le volume ne contient qu’un nouveau fichier de rapport final. Journal `private/phase81-pdf-limit-result.log`.
- **B** · Playwright a vérifié 15 combinaisons compte/format sur ordinateur, tablette et mobile, les deux vues archivées et l’absence de débordement horizontal, d’exception JavaScript ou de réponse API 5xx sur ces écrans. Trois lectures de dossiers supplémentaires ont réussi sur Compose. Elles couvrent le stage d’été IID archivé et son PDF signé, le PFE GI archivé et son PV avec note finale et l’export CSV GI sur l’année archivée. Les captures sont sous `private/phase81-browser/`.
- **D** · Les requêtes indépendantes [dashboard.sql](../../scripts/qa/phase81/dashboard.sql) et les vérifications [dashboard.mjs](../../scripts/qa/phase81/dashboard.mjs) concordent sur les quatre combinaisons année/filière. Elles vérifient aussi 12 nombres de lignes CSV. Journaux `private/phase81-dashboard-sql.jsonl` et `private/phase81-dashboard-http.log`.
- **S** · Les sept scénarios [http-check.mjs](../../scripts/qa/phase81/http-check.mjs) passent sur le JAR corrigé. Ils couvrent les rôles, le CSRF, les documents, la désactivation, les décisions contradictoires sur l’entreprise et l’offre, le dépôt et l’entretien, la convention signée et l’archivage. Le premier `403` inattendu provenait d’un jeton conservé par le script après invalidation de session. Le client React récupère un jeton pour chaque mutation. Le script renouvelle maintenant aussi son jeton avant la connexion.
- **L** · Charge Node en boucle locale avec sessions réelles, lectures mixtes et mesure CPU/RSS des processus serveur. Résultats ci-dessous.
- Vitest a exécuté 3 tests avec `npm.cmd test -- --configLoader native`. ESLint a réussi avec `npm.cmd run lint`.

### Correspondance des tests nommés

| Preuve | Tests et assertions réexécutés |
|---|---|
| C1 | `AccountsIntegrationTest.registrationValidatesUniquenessRoleAndArchive` et `PrototypeSmokeTest.bcryptPasswordEncoderWorksOnJava25` |
| C2 | `AccountsIntegrationTest.companyDecisionIsVisibleInProfileNotificationsAndAudit` |
| C3 | `AccountsIntegrationTest.coordinatorCreatesTeacherAndTeacherUpdatesOwnProfile` et `RecruitmentIntegrationTest.lifecycleDocumentsInterviewsReasonsAndArchive` |
| C4 | `AccountsIntegrationTest.sessionsAndStudentScopeAreEnforced` et `persistedRevisionRejectsSessionAbsentFromLocalRegistryAfterReactivation` |
| R1 | `RecruitmentIntegrationTest.validationCatalogAndPublishedFieldsFollowScope` |
| R2 | `RecruitmentIntegrationTest.lifecycleDocumentsInterviewsReasonsAndArchive` |
| R3 | `OfferPolicyTest` et `RecruitmentIntegrationTest.changedDurationBoundsProtectNewOffersAndPreservePublishedOnes`, `concurrentDurationUpdatesCannotCrossTheBounds` |
| R4 | `RecruitmentIntegrationTest.scheduledClosureReconcilesCapacityAndPreservesArchivedOffers` |
| R5 | `RecruitmentIntegrationTest.concurrentDuplicateAndActiveLimit`, `concurrentAcceptancesCannotTakeTheSameLastSeat`, `concurrentConfirmationsCreateOneConventionAndReleaseOtherReservation`, `deleteAndSubmissionAreSerialized` |
| R6 | `RecruitmentIntegrationTest.deadlineIsExclusiveAndExpirationCanRaceConfirmation`, `archivingPreventsAnAlreadySelectedAcceptanceFromExpiring`, `rollbackPreservesBothAcceptancesIfConventionInsertFails` |
| V1 | `ConventionIntegrationTest.pfeReportSchedulingNotesAndVersionedCorrection` |
| V2 | `ConventionIntegrationTest.fullLifecycleSignedPdfReportsCommentsAndEvaluation` et `ConventionPolicyTest` |
| V3 | `ConventionIntegrationTest.amendmentChangesEffectiveTermsAndPreservesBothPdfSnapshots`, `approvalIsSerializedAndCivilYearSequenceIsUnique`, `approvalRollbackRestoresConventionSequenceAuditAndNotification`, `cancellationRacesSignatureWithoutChangingApplication` |
| V4 | `ConventionIntegrationTest.competingAssignmentsCannotExceedTeacherCapacity`, `recurringAlertsAreIdempotentAndDeadlinesApply`, `archivingPreventsAnAlreadySelectedUnsignedConventionAlert`, `archivingPreventsAnAlreadySelectedProgressReminder` |
| V5 | `ConventionIntegrationTest.simultaneousReservationsWithDistinctJuriesCannotShareARoom` |
| V6 | `ConventionIntegrationTest.academicNumericParametersArePersistedAndEditableByTheCoordinator`, `changesToMentionThresholdsApplyOnlyToNewlyValidatedConventions`, `DefensePolicyTest`, `DashboardCsvTest` |

## Audit métier

### A. Coordinateurs et filières

`CoordinatorBootstrap` crée le premier coordinateur si le bootstrap est activé et qu’aucun coordinateur n’existe. Il ne remplace pas un compte existant. Les filières viennent des référentiels Flyway. Le seed crée les deux attributions fictives. Le JAR n’expose ni inscription publique de coordinateur, ni création de filière, ni réattribution du rôle. La création d’une filière institutionnelle et la nomination ou le remplacement d’un coordinateur nécessitent une procédure d’administration approuvée. Les deux coordinateurs peuvent consulter leurs indicateurs. Le service de gestion des comptes refuse les opérations sur les comptes coordinateurs ainsi que la mutation d’un étudiant d’une autre filière. Les entreprises et les enseignants ont une gestion transversale dans le modèle actuel.

### B. Étudiants

L’inscription rend le compte utilisable immédiatement. L’application valide les champs, l’unicité du numéro et de l’e-mail, une filière active, une année active et un niveau de 1 à 5. Elle ne rapproche pas ces données d’un registre académique externe. L’éligibilité à l’offre est contrôlée au dépôt. Il n’existe pas de validation préalable par un coordinateur. La désactivation modifie la révision persistée, ce qui invalide aussi une session étrangère au registre mémoire local. La réactivation ne restaure pas cette session.

### C. Entreprises et offres communes

La demande d’entreprise est une file globale, sans filière d’appartenance ni destinataire coordinateur assigné à l’inscription. Une décision sur une entreprise verrouille sa ligne MySQL et exige `EN_ATTENTE`. Pour une offre commune, Q5 approuve une décision unique par un coordinateur d’une filière ciblée. La file commune ne donne pas accès aux candidatures de la filière voisine. Le contrôle de validation de l’entreprise intervient dans le service qui crée, soumet et approuve les offres.

Sur la référence, une approbation suivie d’un refus renvoie `200/409`. En concurrence, l’entreprise fictive 53 a reçu `200/200`. MySQL a enregistré `VALIDATION_ENTREPRISE` et `REFUS_ENTREPRISE` pour le même dossier et conservé `REFUSEE`, venant de la deuxième écriture. La cause est le préchargement de l’entité liée au compte dans le contexte Hibernate. Le verrou SQL acquis ensuite n’actualise pas son état déjà chargé. La correction établit le lien compte/entreprise par une projection scalaire. La décision charge ensuite l’état directement sous verrou. Le test de régression attend que les deux transactions soient en attente dans `performance_schema.data_lock_waits`, puis vérifie un seul succès, une seule décision, une seule notification interne et une seule entrée d’outbox. Il échoue sur la référence avec `409 attendu, 200 obtenu` et réussit sur le code corrigé. Journaux `private/phase81-regression-red.log` et `private/phase81-regression-green.log`.

Sur le JAR corrigé, les deux courses HTTP entreprise et offre commune renvoient chacune `200/409`. L’offre commune validée apparaît aux deux étudiants. Le coordinateur GI reçoit un refus de lecture de la candidature IID. Le SQL relève une décision par entreprise dans le rejeu.

### D. Entretiens

L’acceptation et le refus motivé passent par l’état `ENTRETIEN`. La planification exige une date future et notifie l’étudiant. Le service ne compare pas l’heure de décision avec le rendez-vous prévu. La programmation unique ne dispose pas de transition de report, d’annulation ou d’absence. Un entretien passé reste consultable. Les changements de lieu, heure ou lien et leur notification nécessitent un arbitrage préalable. Aucun état métier supplémentaire n’est introduit.

Le scénario A5 observe les refus d’acceptation et de refus avant la planification, du rendez-vous passé, de la seconde programmation et du retrait après acceptation. L’acceptation avant le rendez-vous futur réussit. La confirmation rejouée renvoie la même convention. La jointure SQL finale retrouve une candidature `CONFIRMEE`, une convention `SIGNEE`, un entretien et son année archivée.

### E. Conventions et signatures

L’étudiant, l’entreprise, l’enseignant affecté et le coordinateur de la filière disposent de droits de lecture selon leur relation au dossier. Le dépôt du document signé revient à l’étudiant ou à l’entreprise propriétaire sur une convention validée et avant le début. Le coordinateur de la filière valide le passage à `SIGNEE` avec PDF, tuteur et encadrant. La signature est une vérification administrative du dépôt. Elle n’authentifie pas les paraphes du PDF. La convention signée est immuable et les modifications passent par un avenant. Les identités utilisées pour signer ne doivent pas être déléguées implicitement.

Une approbation électronique interne est réalisable avec trois validations nominatives, attachées à la même version de convention, une piste d’audit, des transitions idempotentes et une remise à zéro en cas de nouvelle version. Il faut arbitrer le sens de chaque approbation et le traitement du retrait ou du refus. Le dépôt PDF de F4.5 reste nécessaire. L’approbation interne seule ne constitue pas une signature électronique qualifiée.

### F. Statistiques des deux coordinateurs

| Filière | Année | Étudiants | Placés | Taux | Offres | Conventions à valider | Soutenances |
|---|---|---:|---:|---:|---:|---:|---:|
| IID | 2026–2027 | 14 | 5 | 35,71 % | 20 | 0 | 2 |
| GI | 2026–2027 | 14 | 4 | 28,57 % | 20 | 0 | 2 |
| IID | 2025–2026 | 6 | 4 | 66,67 % | 5 | 0 | 2 |
| GI | 2025–2026 | 6 | 4 | 66,67 % | 5 | 0 | 2 |

Les ventilations par ville, secteur et enseignant correspondent au SQL indépendant. Le nombre d’étudiants sans stage concorde avec l’export. Les offres communes sont comptées dans les deux filières auxquelles elles sont destinées. Une convention en attente non nulle n’a pas été observée sur ce jeu au moment de la comparaison. Le rejeu après création d’un dossier IID a comparé les neuf statuts de candidature pour les quatre couples filière/année via les listes HTTP filtrées. Les écarts attendus du jeu muté apparaissent dans `private/phase81-dashboard-http-status.log`. L’API du tableau coordinateur n’expose pas une agrégation par statut de candidature ni un indicateur de soutenance. La liste des candidatures et l’export des soutenances existent. Un graphique agrégé serait un ajout au périmètre du tableau demandé par F7.3.

## Sécurité, concurrence et résilience

Les vérifications défensives ciblent des ressources fictives et les décisions de refus attendues, sans construction de chaînes d’exploitation. Les cas portent sur le rôle, la propriété, les filières, les PDF, des documents non PDF, le CSRF et la révocation. L’échappement des valeurs rendues par React et le paramétrage des valeurs dans les requêtes ont fait l’objet d’une revue de code ciblée. Cette revue ne constitue pas une campagne dynamique XSS ou injection SQL.

Le CV ciblé par l’essai de fichier invalide conserve son chemin SQL et son empreinte SHA-256. Seuls les trois fichiers attendus des opérations autorisées apparaissent sur le stockage de recette. Les cas refusés n’ont pas chacun une photographie exhaustive de toutes les tables. Le scénario d’archivage refuse la clôture au coordinateur GI, autorise le coordinateur IID configuré, maintient l’accès à la convention signée et bloque une modification de l’offre après clôture.

MySQL a exécuté les courses de dépôt, plafond actif, dernière place, confirmation, création de convention, validation de convention, affectation et conflits de salle ou de jury. Les tests ont aussi vérifié les notifications dédupliquées, l’archivage en concurrence avec une expiration ou un rappel et le rollback lors d’une insertion de convention en erreur.

Playwright a vérifié l’accès aux tableaux de bord et aux archives. L’entreprise a créé et soumis une offre commune dans l’interface. IID a publié l’offre. Sur l’écran GI ouvert avant la publication, le refus contradictoire a reçu HTTP 409 et l’interface a affiché le conflit. Les deux étudiants ont retrouvé l’offre en combinant titre, ville, entreprise, compétence et type, puis l’API navigateur a renvoyé des offres distinctes sur deux pages. Le script a aussi clôturé une année supplémentaire du seul schéma natif de recette. Le contrôle de clôture est absent pour GI et l’opération réussit pour le coordinateur IID configuré. MySQL retrouve `active=0`, `cloturee=1` et une date de clôture. Les cycles stage d’été, PFE et jurys sont démontrés par des tests de services/HTTP MySQL et par les données déjà constituées. Les huit parcours demandés ne sont pas tous démontrés de bout en bout par manipulation de l’interface.

## Performance

Seuils fixés avant l’essai dans [load.mjs](../../scripts/qa/phase81/load.mjs) · lecture P95 ≤ 1 000 ms, P99 ≤ 2 500 ms, connexion P95 ≤ 18 000 ms et erreurs ≤ 1 %. Mesure de 12 s par palier pour les lectures, précédée d’une vague de connexions, sur un poste à 8 CPU logiques et environ 8 Gio de RAM. Les utilisateurs virtuels partagent des profils fictifs avec des sessions distinctes. Les lectures couvrent les tableaux, le catalogue, les filtres, les candidatures et les exports.

| Sessions | Connexion moy. / P95 / P99 ms | Lecture moy. / P95 / P99 ms | Lectures/s | Erreurs | Verdict |
|---:|---:|---:|---:|---:|---:|
| 10 | 1 337 / 1 600 / 1 600 | 163 / 529 / 1 685 | 30,98 | 0 % | PASS |
| 50 | 2 135 / 2 939 / 2 985 | 564 / 1 649 / 2 365 | 66,41 | 0 % | FAIL P95 |
| 100 | 2 919 / 4 010 / 4 086 | 1 173 / 2 847 / 3 395 | 64,49 | 0 % | FAIL P95 et P99 |

Les longueurs de campagne et l’exécution locale limitent la portée des résultats. Le débit plafonne entre 50 et 100 sessions. La JVM a consommé 159,34 secondes CPU pendant l’échantillonnage et atteint environ 589 Mio de RSS. Le compteur MySQL associé au processus de lancement est resté à 0 seconde CPU et environ 1 Mio de RSS. Il est écarté comme mesure du serveur réel. Les données ne suffisent pas à attribuer le plafonnement à une requête ou une ressource particulière.

Les débits de connexion ont atteint respectivement 5,96, 16,72 et 23,44 requêtes/s. Les mesures brutes et les échantillons ressources sont consignés dans `private/phase81-load.jsonl` et `private/phase81-load-resources.csv`.

## Docker Compose et cohérence du jeu principal

Compose v5.7.0 a été utilisé avec des volumes dédiés. La première tentative de seed a rencontré un système de fichiers interne Docker en lecture seule pendant l’import d’une couche de l’image JDK. La relance compile les classes du seed avec le JDK local et les exécute avec le JRE de l’image applicative existante, sur le réseau privé et le volume documentaire Compose.

Le JAR de référence est monté à l’état sain sur le port 38082, avec MySQL 26.10.0 et Mailpit sur 38083. Le seed a appliqué les huit migrations, contrôlé les 53 clés étrangères, ouvert 328 PDF et retrouvé les 305 fichiers privés. Spring Boot a démarré sur le schéma migré. Le contrôle navigateur des dossiers, PDF et CSV s’est exécuté contre ce JAR. Le rejeu des décisions après correction a utilisé le JAR natif isolé. Journal `private/phase81-compose-runtime.log`.

L’arrêt contrôlé de Mailpit a laissé l’entrée d’outbox 30 en `EN_ATTENTE` en incrémentant ses tentatives. Après redémarrage, l’entrée est passée à `ENVOYEE` et Mailpit a reçu les messages du lot, avec 20 messages présents à la lecture. L’arrêt de MySQL fait passer la sonde Actuator à HTTP 503. La sonde retrouve HTTP 200 après le redémarrage de MySQL. Journal `private/phase81-compose-resilience-result.log`.

Une seconde coupure SMTP a été déclenchée avec deux JAR Compose sains sur le même schéma. L’entrée fictive 523 a enregistré une tentative échouée puis est passée à `ENVOYEE` en MySQL. La recherche ciblée dans Mailpit par son destinataire a retrouvé un message à l’issue du rejeu. Le contrôle initial par liste générale du script ne l’avait pas retrouvé. La concurrence est démontrée par deux instances actives sur ce jeu et la vérification de réception unique reste limitée à ce message. Journal `private/phase81-smtp-concurrent.log`.

La recréation de l’application par `docker compose up -d --force-recreate --no-deps --wait app` a changé l’identifiant du conteneur, puis la sonde a répondu HTTP 200. Les 11 empreintes SQL et les 305 empreintes de fichiers sélectionnées étaient identiques. Le dump de recette est restauré dans le schéma séparé `stageensa_81_restore`. Les mêmes 11 empreintes SQL et les SHA-256 des 305 fichiers copiés concordent après restauration.

L’acceptation d’un e-mail par SMTP peut précéder la validation de la transaction MySQL. Une panne dans cette fenêtre peut provoquer une nouvelle remise au récepteur au prochain passage. La reprise testée ne garantit pas une remise exactement une fois dans ce scénario.

La comparaison avant/après en lecture seule a confirmé l’égalité de 11 empreintes de tables métier dans `stageensa_dev`, des 305 empreintes de fichiers et de l’empreinte de la sauvegarde historique. Les PDF en base sont couverts par les empreintes des conventions et des PV. Le schéma compte toujours 8 migrations réussies. Le comptage final confirme les 2 filières, 40 étudiants, 2 coordinateurs, 10 enseignants, 15 entreprises, 15 tuteurs, 40 offres, 100 candidatures, 30 entretiens, 20 conventions, 40 rapports, 12 évaluations et 8 soutenances. Le port principal 8080 ne répondait pas à la sonde pendant cette reprise. Les tests ont utilisé exclusivement les JAR de recette.

## Anomalies et arbitrages

| Priorité | Constat | Cause ou suite |
|---|---|---|
| P0 | Écrasement d’une décision entreprise en concurrence | Référence et test MySQL reproduits. Correction du chargement de l’état sous verrou, avec régression vérifiant l’historique et les notifications. |
| Porte de sortie | Seuils P95/P99 dépassés à 50 ou 100 sessions | Déclencheur reproduit par paliers. Cause interne non attribuée. Mesurer la latence par endpoint, les requêtes SQL et la saturation du pool avant une modification. |
| Environnement | Échec initial d’import de l’image JDK Docker | Le moteur a signalé un stockage interne en lecture seule. Réutilisation du JRE existant et compilation locale. |
| P2 | Décision possible avant l’heure de rendez-vous | Le contrôle date future s’applique à la planification. Faire valider les règles de présence, d’absence, de report et de décision avant de modifier le modèle. |
| P2 | La nomination d’un coordinateur au-delà du bootstrap dépend du provisionnement | Formaliser une procédure institutionnelle et l’administration des filières sans modifier la séparation des rôles. |
| P3 | Agrégats de candidatures par état et de soutenances absents de la synthèse | Arbitrer leur ajout, les filtres et les droits avec le binôme. |

Pour la Phase 8.2, arbitrer la source du numéro étudiant et le contrôle d’appartenance, désigner les responsables de la file entreprises, cadrer le cycle d’entretien et les trois approbations internes. Garder la validation globale des offres communes tant que Q5 reste en vigueur. La Phase 8.2 attend une validation humaine.

## Porte de sortie

| Vérification | Statut |
|---|---|
| Réévaluation des 84 exigences et traçabilité | PASS |
| Scénarios IID/GI, décision entreprise et décision sur une offre commune | PASS |
| Défaut d’intégrité concurrent P0, correction et nouvelle régression MySQL | PASS |
| Charge à 10 sessions | PASS |
| Charge à 50 et 100 sessions | FAIL |
| Playwright sur les trois formats et lecture des dossiers, PDF et CSV | PASS |
| Huit parcours complets joués dans le navigateur | PARTIAL |
| Compose, seed, Flyway, redémarrage MySQL, recréation JAR et restauration | PASS |
| Reprise SMTP après panne d’une instance Mailpit | PASS |
| Traitement SMTP avec deux instances applicatives en concurrence | PASS sur le message de recette |
| Empreintes de la base principale, documents et sauvegarde historique préservées | PASS |

## Matrice des 84 exigences

PASS indique une preuve rejouée des comportements décrits. PARTIAL signale une partie de l’exigence ou de sa recette à reprendre. Les limites transversales de conteneur, de navigateur et de charge restent des portes de sortie indépendantes.

### Comptes et sécurité

| Exigence | Statut | Observation | Preuve de Phase 8.1 |
|---|---|---|---|
| F1.1 | PASS | Inscription, unicité, niveau et année | C1 |
| F1.2 | PASS | Inscription entreprise en attente, connexion et décision visible | C2 |
| F1.3 | PASS | Création par coordinateur, profil enseignant et rôles | C3 |
| F1.4 | PASS | Sessions, quatre rôles et affichage des écrans | C4, B |
| F1.5 | PASS | Profil et CV PDF, refus de fichiers invalides | C3, C4, R2, S |
| F1.6 | PASS | Validation ou refus et journalisation, avec une seule décision sous concurrence après correction | C2, régression entreprise |
| F1.7 | PASS | Désactivation, réactivation et invalidation de sessions | C4 |
| RG1 | PASS | Normalisation, unicité de l’e-mail et BCrypt | C1 |
| RG2 | PASS | Rôle serveur unique et restriction de la création d’enseignant | C1, C3 |
| RG3 | PASS | Entreprise non validée connectable, création d’offre refusée | C2, R1 |
| RG4 | PASS | Numéro unique et rattachement validé à une année et une filière | C1 |
| RG5 | PASS | Session révoquée et révision persistante après réactivation | C4 |
| RG6 | PARTIAL | Périmètres contrôlés par les tests. Couverture HTTP et absence d’écriture vérifiées sur les cas consignés | C4, R1, R2, V1, S |

### Offres

| Exigence | Statut | Observation | Preuve de Phase 8.1 |
|---|---|---|---|
| F2.1 | PASS | Saisie d’une offre et contrôle du calendrier et du propriétaire | R1, R3 |
| F2.2 | PASS | Brouillon, décision et protection des champs publiés | R1 |
| F2.3 | PASS | Décision et périmètre de validation | R1 |
| F2.4 | PASS | Catalogue, recherche et filtres combinés dans le navigateur, pagination par HTTP | R1, B, L |
| RG7 | PASS | Propriétaire et ciblage de filière | R1 |
| RG8 | PASS | Durées nominales, bornes configurables et concurrence | R3 |
| RG9 | PASS | Cycle de publication et édition des champs protégés | R1 |
| RG10 | PASS | Date limite stricte et calcul calendaire | R3 |
| RG11 | PASS | Visibilité et expiration | R1, R4 |
| RG12 | PASS | Modification limitée après publication | R1 |
| RG13 | PASS | Clôture selon capacité et échéance, conservation des archives | R4 |
| RG14 | PASS | Suppression opposée à un dépôt concurrent, sans candidature orpheline | R5 |

### Candidatures et entretiens

| Exigence | Statut | Observation | Preuve de Phase 8.1 |
|---|---|---|---|
| F3.1 | PASS | Dépôt, pièces et conflits d’éligibilité ou de capacité active | R2, R5 |
| F3.2 | PASS | Lecture, statut et périmètre de la candidature | R2 |
| F3.3 | PASS | Examen, entretien, décision et refus motivé | R2 |
| F3.4 | PASS | Planification future et notification interne | R2 |
| F3.5 | PASS | Retrait autorisé et transition interdite | R2 |
| F3.6 | PASS | Confirmation concurrente, annulation, expiration et rollback | R5, R6 |
| RG15 | PASS | Unicité du couple étudiant/offre avec concurrence | R5 |
| RG16 | PASS | Candidature limitée à la filière et au niveau PFE | R2, V1 |
| RG17 | PASS | Plafond de candidatures actives, y compris en concurrence | R5 |
| RG18 | PASS | Cycle, retrait et transitions refusées | R2 |
| RG19 | PASS | Refus motivé et visible par le candidat | R2 |
| RG20 | PASS | Dernière place, un seul succès sous concurrence | R5 |
| RG21 | PASS | Validation du rendez-vous futur et événement notifié | R2 |
| RG22 | PASS | Échéance exclusive, annulation et concurrence expiration/confirmation | R5, R6 |
| RG23 | PASS | Confirmation unique par étudiant/type/année en concurrence | R5 |

### Conventions

| Exigence | Statut | Observation | Preuve de Phase 8.1 |
|---|---|---|---|
| F4.1 | PASS | Création atomique de la convention | R5, R6 |
| F4.2 | PASS | Dossier, tuteur, missions et gratification | V1, V2 |
| F4.3 | PASS | Validation, refus et rollback de décision | V2, V3 |
| F4.4 | PASS | PDF de convention et numéro unique | V2, V3, P |
| F4.5 | PASS | Dépôt signé, affectation préalable et signature par coordinateur | V2, V3 |
| RG24 | PASS | Relation 1:1 et rollback en cas d’erreur à l’insertion | R5, R6 |
| RG25 | PASS | Complétude du dossier et montant positif | V2 |
| RG26 | PASS | Transitions, refus et concurrence annulation/signature | V2, V3 |
| RG27 | PASS | Validation et signature avant début | V2 |
| RG28 | PASS | Alerte, délai et déduplication | V4 |
| RG29 | PASS | Avenant et intégrité des pièces originales | V3 |
| RG30 | PASS | Numérotation annuelle et concurrence de validation | V3, P |

### Encadrement et suivi

| Exigence | Statut | Observation | Preuve de Phase 8.1 |
|---|---|---|---|
| F5.1 | PASS | Affectation, charge et compétition à proximité du plafond | V2, V4 |
| F5.2 | PASS | Dépôt, échéance, rappel et fenêtre | V2, V4 |
| F5.3 | PASS | Commentaires encadrant/tuteur et accès tiers refusé | V2 |
| F5.4 | PASS | Grille, calcul, unicité et évaluation après la fin | V2 |
| RG31 | PASS | Tuteur et enseignant affectés préalablement à la signature | V2 |
| RG32 | PASS | Charge de huit étudiants et conflit concurrent | V4 |
| RG33 | PASS | Fenêtre de suivi et rappel dédupliqué | V4 |
| RG34 | PASS | Période de dépôt valide et dépôt tardif refusé | V2 |
| RG35 | PASS | Acteur autorisé et persistance des commentaires | V2 |
| RG36 | PASS | Évaluation unique après fin et notes bornées | V2 |

### Soutenances et notes

| Exigence | Statut | Observation | Preuve de Phase 8.1 |
|---|---|---|---|
| F6.1 | PASS | Rapport préalable, seuil exact, dépassement d’un octet refusé et téléchargement conforme | V1, P20 |
| F6.2 | PASS | Trois jurés distincts incluant l’encadrant | V1 |
| F6.3 | PASS | Planning et conflits concurrents de salle et de jury | V1, V5 |
| F6.4 | PARTIAL | Planification et notifications en persistance. Livraison SMTP des convocations à prouver | V1 |
| F6.5 | PASS | Saisie, calcul et correction versionnée | V1 |
| RG37 | PASS | Résultat PFE et résultat hors PFE | V1, V2 |
| RG38 | PASS | Rapport préalable, seuil HTTP exact et soutenance après la fin du stage | V1, P20 |
| RG39 | PASS | Jury distinct et encadrant requis | V1 |
| RG40 | PASS | Conflit de salle ou de jury et bornes de créneau | V1, V5 |
| RG41 | PASS | Pondérations exactes et bornage des notes | V1, V6 |
| RG42 | PASS | Admission, seuils, mentions et effet prospectif | V6 |
| RG43 | PASS | Verrou après PV, correction et versions préservées | V1 |

### Notifications, pilotage et archives

| Exigence | Statut | Observation | Preuve de Phase 8.1 |
|---|---|---|---|
| F7.1 | PASS | Notifications et outbox en base, tentative pendant la panne puis livraison à Mailpit | C2, V1, V4, Compose |
| F7.2 | PASS | Tableau étudiant et données de convention | B, S |
| F7.3 | PASS | Indicateurs obligatoires comparés au SQL pour deux filières et deux années | D, B |
| F7.4 | PARTIAL | Douze exports et nombres de lignes concordants, neutralisation CSV en test. Comparaison exhaustive ligne par ligne non reprise | D, V6 |
| F7.5 | PASS | Décisions, motifs et rollback du journal | C2, V3 |
| RG44 | PARTIAL | Destinataires et outbox prouvés sur plusieurs événements. Pas de validation complète des deux canaux pour chaque événement | C2, V1, V4 |
| RG45 | PASS | Historisation de décisions et restauration après rollback | C2, V3 |
| RG46 | PASS | Paramètres persistés, bornés et effets prospectifs vérifiés | R3, V6 |
| RG47 | PASS | Étudiants distincts et conventions signées, comparaison entre SQL, API et navigateur | D, B |
| RG48 | PASS | Lecture archivée et exclusions lors de courses d’archivage | B, R6, V4 |
