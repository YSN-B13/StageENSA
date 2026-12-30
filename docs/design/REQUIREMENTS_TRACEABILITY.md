# Traçabilité des exigences — StageENSA

## Phase 8.3 — Matrice des 84 exigences originales

Les codes C1–C4, R1–R6 et V1–V6 renvoient aux cas Java nommés dans le [registre de recette 8.1](../reports/PHASE_08_01_HARD_TESTING_REPORT.md). Le [rapport final](../reports/FINAL_ACCEPTANCE_REPORT.md) identifie les journaux du candidat 8.3. Les preuves des phases précédentes restent historiques. Qualification 8.3 : **84/84 PASS** sur le JAR final et les vérifications de recette associées.

| Exigence | Statut 8.3 | Critère de recette | Contrôle |
|---|---|---|---|
| F1.1 | PASS | Inscription, unicité, niveau et année | C1 |
| F1.2 | PASS | Inscription entreprise en attente, connexion et décision visible | C2 |
| F1.3 | PASS | Création par coordinateur, profil enseignant et rôles | C3 |
| F1.4 | PASS | Sessions, quatre rôles et affichage des écrans | C4, Playwright quatre rôles |
| F1.5 | PASS | Profil et CV PDF, refus de fichiers invalides | C3, C4, R2, parcours UI CV |
| F1.6 | PASS | Validation ou refus et journalisation, avec une seule décision sous concurrence après correction | C2, EXT-03 |
| F1.7 | PASS | Désactivation, réactivation et invalidation de sessions | C4 |
| RG1 | PASS | Normalisation, unicité de l’e-mail et BCrypt | C1 |
| RG2 | PASS | Rôle serveur unique et restriction de la création d’enseignant | C1, C3 |
| RG3 | PASS | Entreprise non validée connectable, création d’offre refusée | C2, R1 |
| RG4 | PASS | Numéro unique et rattachement validé à une année et une filière | C1 |
| RG5 | PASS | Session révoquée et révision persistante après réactivation | C4 |
| RG6 | PASS | Isolation par rôle, propriétaire, filière et année, avec 160 réponses API vérifiées. | C4, R1, R2, V1, matrice HTTP 160 |
| F2.1 | PASS | Saisie d’une offre et contrôle du calendrier et du propriétaire | R1, R3 |
| F2.2 | PASS | Brouillon, décision et protection des champs publiés | R1 |
| F2.3 | PASS | Décision et périmètre de validation | R1 |
| F2.4 | PASS | Catalogue, recherche et filtres combinés dans le navigateur, pagination par HTTP | R1, Playwright publication et filtres, campagne de charge |
| RG7 | PASS | Propriétaire et ciblage de filière | R1 |
| RG8 | PASS | Durées nominales, bornes configurables et concurrence | R3 |
| RG9 | PASS | Cycle de publication et édition des champs protégés | R1 |
| RG10 | PASS | Date limite stricte et calcul calendaire | R3 |
| RG11 | PASS | Visibilité et expiration | R1, R4 |
| RG12 | PASS | Modification limitée après publication | R1 |
| RG13 | PASS | Clôture selon capacité et échéance, conservation des archives | R4 |
| RG14 | PASS | Suppression opposée à un dépôt concurrent, sans candidature orpheline | R5 |
| F3.1 | PASS | Dépôt, pièces et conflits d’éligibilité ou de capacité active | R2, R5 |
| F3.2 | PASS | Lecture, statut et périmètre de la candidature | R2 |
| F3.3 | PASS | Examen, entretien, décision et refus motivé | R2 |
| F3.4 | PASS | Planification future et notification interne | R2, EXT-04, SMTP |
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
| F4.1 | PASS | Création atomique de la convention | R5, R6 |
| F4.2 | PASS | Dossier, tuteur, missions et gratification | V1, V2 |
| F4.3 | PASS | Validation, refus et rollback de décision | V2, V3 |
| F4.4 | PASS | PDF de convention et numéro unique | V2, V3, P |
| F4.5 | PASS | Dépôt signé, affectation préalable et signature par coordinateur | V2, V3, Playwright dépôt manuel |
| RG24 | PASS | Relation 1:1 et rollback en cas d’erreur à l’insertion | R5, R6 |
| RG25 | PASS | Complétude du dossier et montant positif | V2 |
| RG26 | PASS | Transitions, refus et concurrence annulation/signature | V2, V3 |
| RG27 | PASS | Validation et signature avant début | V2 |
| RG28 | PASS | Alerte, délai et déduplication | V4 |
| RG29 | PASS | Avenant et intégrité des pièces originales | V3 |
| RG30 | PASS | Numérotation annuelle et concurrence de validation | V3, P |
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
| F6.1 | PASS | Rapport préalable, seuil exact, dépassement d’un octet refusé et téléchargement conforme | V1, limite HTTP PDF |
| F6.2 | PASS | Trois jurés distincts incluant l’encadrant | V1 |
| F6.3 | PASS | Planning et conflits concurrents de salle et de jury | V1, V5 |
| F6.4 | PASS | Convocation avec date, salle et lien du dossier, pour l’étudiant et les trois membres du jury. | V1, convocation HTTP, SMTP |
| F6.5 | PASS | Saisie, calcul et correction versionnée | V1 |
| RG37 | PASS | Résultat PFE et résultat hors PFE | V1, V2 |
| RG38 | PASS | Rapport préalable, seuil HTTP exact et soutenance après la fin du stage | V1, limite HTTP PDF |
| RG39 | PASS | Jury distinct et encadrant requis | V1 |
| RG40 | PASS | Conflit de salle ou de jury et bornes de créneau | V1, V5 |
| RG41 | PASS | Pondérations exactes et bornage des notes | V1, V6 |
| RG42 | PASS | Admission, seuils, mentions et effet prospectif | V6 |
| RG43 | PASS | Verrou après PV, correction et versions préservées | V1 |
| F7.1 | PASS | Notifications internes rapprochées de l’outbox et des remises SMTP du récepteur de recette. | C2, V1, V4, SMTP |
| F7.2 | PASS | Tableau étudiant et données de convention | Playwright tableaux et parcours IID/GI |
| F7.3 | PASS | Indicateurs obligatoires comparés au SQL pour deux filières et deux années | Oracle SQL complet, Playwright tableaux |
| F7.4 | PASS | Dix-huit exports comparés cellule par cellule, neutralisation des formules et refus des accès interdits. | CSV 18, V6 |
| F7.5 | PASS | Décisions, motifs et rollback du journal | C2, V3 |
| RG44 | PASS | Trente types historiques et huit types supplémentaires, sans doublon dans les scénarios garantis. | Corpus SMTP et test de délai ambigu |
| RG45 | PASS | Historisation de décisions et restauration après rollback | C2, V3 |
| RG46 | PASS | Paramètres persistés, bornés et effets prospectifs vérifiés | R3, V6 |
| RG47 | PASS | Étudiants distincts et conventions signées, comparaison entre SQL, API et navigateur | Oracle SQL complet, Playwright tableaux |
| RG48 | PASS | Lecture archivée et exclusions lors de courses d’archivage | R6, V4, Playwright archive et matrice HTTP 160 |

## Phase 8.3 — Matrice des six extensions

**6/6 PASS.**

| Extension | Statut 8.3 | Vérifications de recette |
|---|---|---|
| EXT-01 | PASS | CLI filière QA83, nomination, remplacement, protection du dernier titulaire, désactivation et refus des sessions révoquées. |
| EXT-02 | PASS | Inscription, refus, resoumission, validation concurrente, isolation filière, accès aux candidatures et remises SMTP. |
| EXT-03 | PASS | Décisions IID et GI, demande QA83, publication partielle, conflit sur la dernière place commune et remises SMTP. |
| EXT-04 | PASS | Entretien planifié, annulé, reporté, réalisé, absent, conflit de révision et acceptation prématurée interdite. |
| EXT-05 | PASS | Validation et trois signatures dans Playwright, preuves et PDF final, accès interdit, version, doubles signatures, course et dépôt manuel. |
| EXT-06 | PASS | Oracle SQL indépendant, 17 indicateurs et six graphiques sur 24 combinaisons dont huit cohortes vides. |

## Historique des qualifications antérieures

Le [rapport de recette finale](../reports/FINAL_ACCEPTANCE_REPORT.md) consigne les preuves des **84 exigences fonctionnelles et règles de gestion PASS** sur le candidat autonome. Le [rapport de migration](../reports/ARCHITECTURE_MIGRATION_REPORT.md) conserve le point de départ de 78 PASS et 6 PARTIAL.

> **Sources** — `Projet_JEE_StageENSA.pdf` (pp. 4–8), `PRD.md` (§3–4) et décisions approuvées.

## Recette Phase 8.1.1

Le [rapport de Phase 8.1.1](../reports/PHASE_08_01_01_REPORT.md) complète les preuves de la Phase 8.1 sur ses quatre exigences partielles. Les 80 autres exigences conservent la preuve de cette phase, référencée au commit `c979133`. La suite de régression du candidat de Phase 8.1.1 a été rejouée sur MySQL.

| Exigence | Statut | Preuve de Phase 8.1.1 |
|---|---|---|
| RG6 | PASS | 160 assertions HTTP sur le JAR final avec neuf comptes, les deux filières et l’anonyme. Empreintes avant/après concordantes sur le schéma et le volume de recette. |
| F7.4 | PASS | Comparaison de 18 exports avec SQL, sur deux filières et trois années. Comparaison des cellules, de l’encodage et des dates, neutralisation des formules et refus attendus. |
| F6.4 | PASS | Convocation réelle sur le JAR final avec les quatre destinataires, le créneau, la salle et le lien du dossier. MySQL, parcours navigateur, reprise après coupure et remise contrôlée dans Mailpit. |
| RG44 | PASS | 30 types et 48 messages. Destinataires et contenus comparés à MySQL, une tentative en échec par message, livraison dans Mailpit après reprise et aucun doublon après deux passages supplémentaires. La fenêtre de risque après acceptation SMTP reste documentée. |

## Recette Phase 8.1

La [matrice de recette Phase 8.1](../reports/PHASE_08_01_HARD_TESTING_REPORT.md#matrice-des-84-exigences) attribue un statut courant à chacune des 36 fonctionnalités et des 48 règles. Elle cite les tests et les contrôles rejoués, les scénarios partiels et la décision NO-GO. Les résultats des phases antérieures ci-dessous servent d’historique.

La régression `AccountsIntegrationTest.conflictingCompanyAccountDecisionsKeepOneAuditAndNotification` complète F1.6, RG3 et RG45. Elle force deux décisions opposées sur le même compte entreprise, puis vérifie les réponses HTTP, l’état, l’historique et l’outbox en MySQL.

## Résultats de vérification Phases 6 et 6.1

Le candidat v7 vérifie les courses MySQL entre archivage et expiration ou rappels. Les seuils de mention RG46 sont configurables et figés à la validation de la convention. Le rapport v7 conserve les résultats historiques et les contrôles de robustesse complémentaires. [Rapport de préparation à la livraison](../reports/FINAL_RELEASE_REPORT.md)

La mission de livraison a ajouté la régression RG13/RG48 dans `RecruitmentIntegrationTest.scheduledClosureReconcilesCapacityAndPreservesArchivedOffers`. Elle a réussi en Java isolé et sur MySQL 26.10.0. La concurrence de deux jobs sur la même offre est vérifiée pour RG13. Voir le [rapport de préparation à la livraison](../reports/FINAL_RELEASE_REPORT.md).

Les preuves actives proviennent de Surefire, Failsafe sur MySQL, de la recette HTTP et de Playwright. Les 84 lignes se rattachent à la [recette académique du candidat 7088f3d](../reports/FINAL_ACCEPTANCE_REPORT.md). Les essais sur le runtime v7 sont conservés comme preuves historiques.

- **Comptes** — [AccountsIntegrationTest.java](../../backend/src/test/java/ma/ensa/stageensa/AccountsIntegrationTest.java)
- **Recrutement** — [RecruitmentIntegrationTest.java](../../backend/src/test/java/ma/ensa/stageensa/RecruitmentIntegrationTest.java)
- **Conventions** — [ConventionIntegrationTest.java](../../backend/src/test/java/ma/ensa/stageensa/ConventionIntegrationTest.java)

| Fonctionnalité | Statut | Preuve ou vérification restante |
|---|---|---|
| F1.1 | PASS | Comptes · inscription et unicité |
| F1.2 | PASS | Comptes et Recrutement · inscription et attente |
| F1.3 | PASS | Comptes · création et profil enseignant |
| F1.4 | PASS | Comptes · connexion, CSRF et sessions |
| F1.5 | PASS | Comptes · périmètre et refus de téléchargement tiers. Playwright · liens et compétences persistés, dépôt et téléchargement du CV. |
| F1.6 | PASS | Comptes · décision et notification |
| F1.7 | PASS | Comptes · invalidation locale |
| F2.1 | PASS | Recrutement · création d’offre |
| F2.2 | PASS | Recrutement · cycle et édition |
| F2.3 | PASS | Recrutement · décision |
| F2.4 | PASS | Recrutement · visibilité. Playwright · recherche et quatre filtres combinés, aller-retour entre deux pages et résultat vide. |
| F3.1 | PASS | Recrutement · pièces, doublons et plafond |
| F3.2 | PASS | Recrutement · suivi et accès |
| F3.3 | PASS | Recrutement · entretien, acceptation et refus |
| F3.4 | PASS | Recrutement · programmation |
| F3.5 | PASS | Recrutement · retrait |
| F3.6 | PASS | Recrutement · confirmation et rollback |
| F4.1 | PASS | Recrutement · création atomique |
| F4.2 | PASS | Conventions · document et tuteur |
| F4.3 | PASS | Conventions · refus et approbation |
| F4.4 | PASS | Conventions · PDF et séquence |
| F4.5 | PASS | Conventions · signature, avenant et snapshots |
| F5.1 | PASS | Conventions · plafond concurrent |
| F5.2 | PASS | Conventions · dépôt, échéance et rappel |
| F5.3 | PASS | Conventions · commentaires autorisés |
| F5.4 | PASS | Conventions · note et unicité |
| F6.1 | PASS | Phase 6.1 · dépôt HTTP au seuil exact, refus au-delà et contrôle du téléchargement. |
| F6.2 | PASS | Conventions · composition du jury |
| F6.3 | PASS | MySQL · `pfeReportSchedulingNotesAndVersionedCorrection` oppose le même jury dans deux salles. `simultaneousReservationsWithDistinctJuriesCannotShareARoom` oppose deux jurys distincts dans la même salle. Une seule réservation réussit dans chaque course. |
| F6.4 | PASS | Recette historique v7 · notifications internes et 12 envois SMTP pour la planification et les deux PV. |
| F6.5 | PASS | Conventions · notes et deux versions du PV |
| F7.1 | PASS | Conventions · les événements cités dans le sujet sont vérifiés dans l’application et l’outbox pour leurs destinataires. La recette autonome prouve la reprise par SMTP local. |
| F7.2 | PASS | Playwright · tableau étudiant en trois formats, candidatures et conventions comparées à l’API et section échéances affichée. |
| F7.3 | PASS | Conventions · taux et filière |
| F7.4 | PASS | Les trois CSV comparés ligne par ligne avec un SQL indépendant par HTTP. Deux filières, cinq années, archives, en-têtes, cas vides, caractères spéciaux, neutralisation de formule et neuf refus hors rôle. [Script](../../scripts/verify-stageensa-csv.ps1) |
| F7.5 | PASS | Comptes et Conventions · journal et motifs |

| Règle | Statut | Implémentation | Preuve ou vérification restante |
|---|---|---|---|
| RG1 | PASS | AccountService | Compte normalisé, doublon et BCrypt — Comptes |
| RG2 | PASS | AccountService / SecurityConfig | Rôle public imposé et création d’enseignant protégée — Comptes |
| RG3 | PASS | OfferService | Entreprise en attente et validation — Recrutement, Comptes |
| RG4 | PASS | AccountService | Numéro unique, année et filière — Comptes |
| RG5 | PASS | AccountService / SecurityConfig | Révision MySQL, quatre sessions et vérification HTTP sur deux instances historiques v7. |
| RG6 | PASS | ConventionAccess / services métier | Accès croisés par rôle, propriétaire, jury, encadrement et filière. `validationCatalogAndPublishedFieldsFollowScope`, `lifecycleDocumentsInterviewsReasonsAndArchive`, test PFE et comparaison CSV multi-filières. |
| RG7 | PASS | OfferService | Propriété, filières ciblées et accès du coordinateur — Recrutement |
| RG8 | PASS | OfferPolicy / ParametreService / offre | Bornes configurables dans les intervalles normatifs, conservation des offres publiées et mise à jour concurrente vérifiée sur MySQL. |
| RG9 | PASS | OfferService | Brouillon, validation, visibilité et modification publiée — Recrutement |
| RG10 | PASS | OfferPolicyTest | Échéance à J et à la date de début, durée calendaire |
| RG11 | PASS | OfferService | Catalogue et accès direct selon l’état — Recrutement |
| RG12 | PASS | OfferService | Champs protégés après publication — Recrutement |
| RG13 | PASS | OfferClosureJob / ApplicationService | Échéance et capacité vérifiées. Régression sur une offre complète hors confirmation, avec deux jobs du runtime v7 bloqués simultanément sur sa ligne MySQL. Une clôture et une seule entrée d’outbox après libération. |
| RG14 | PASS | OfferService | Course suppression/dépôt avec transactions distinctes — Recrutement |
| RG15 | PASS | ApplicationService | Doublon et dépôt concurrent — Recrutement |
| RG16 | PASS | ApplicationService | PFE et périmètre de filière — Recrutement, Conventions |
| RG17 | PASS | ApplicationService | Plafond concurrent — Recrutement |
| RG18 | PASS | ApplicationService | Cycle, retrait et transitions interdites — Recrutement |
| RG19 | PASS | ApplicationService | Motif, refus et visibilité — Recrutement |
| RG20 | PASS | ApplicationService | Dernière place disputée — Recrutement |
| RG21 | PASS | ApplicationService | Entretien, date future et notifications — Recrutement |
| RG22 | PASS | ApplicationService | Échéance exclusive, rejeu et expiration concurrente — Recrutement |
| RG23 | PASS | ApplicationService | Confirmation concurrente, unicité étudiant/type/année — Recrutement |
| RG24 | PASS | ApplicationService | Convention unique et rollback à l’insertion — Recrutement |
| RG25 | PASS | ConventionService / ConventionPolicy | Dossier incomplet et montant positif — Conventions |
| RG26 | PASS | ConventionService | Refus, correction, signature et annulation concurrente — Conventions |
| RG27 | PASS | ConventionPolicyTest / ConventionService | Borne de validation et de dépôt signé |
| RG28 | PASS | ConventionAlertJob | Rappel concurrent et notification unique — Conventions |
| RG29 | PASS | AvenantService | Effet de l’avenant, intégrité des deux PDF et année archivée — Conventions |
| RG30 | PASS | ConventionNumbers / ConventionPdf | Numéros concurrents et PDF accentué multipage — Conventions |
| RG31 | PASS | ConventionService | Signature subordonnée à l’affectation et au document — Conventions |
| RG32 | PASS | ConventionService | Huit affectations et refus concurrent de la neuvième — Conventions |
| RG33 | PASS | ProgressReportReminderJob | Délai de retard et rejeu concurrent — Conventions |
| RG34 | PASS | SupervisionService | Dépôt au début et dépôt tardif refusé — Conventions |
| RG35 | PASS | SupervisionService | Commentaires d’enseignant et d’entreprise, tiers refusé — Conventions |
| RG36 | PASS | EvaluationPolicy / SupervisionService | Moyenne, prématurité et évaluation concurrente — Conventions |
| RG37 | PASS | DefenseService / SupervisionService | PFE avec soutenance et résultat de stage d’été — Conventions |
| RG38 | PASS | DefenseService / PdfStorageService | Planification sans rapport refusée. HTTP accepte 20 971 520 octets, refuse l’octet supplémentaire sans entrée ni fichier orphelin. |
| RG39 | PASS | DefenseService | Jury distinct avec encadrant — Conventions |
| RG40 | PASS | DefenseRepository / DefenseService | Créneaux concurrents et adjacents — Conventions. Conflit d’un enseignant affecté dans une autre salle confirmé lors de la recette historique v7. |
| RG41 | PASS | DefensePolicyTest / DefenseService | Calcul exact, bornes des notes et pondérations |
| RG42 | PASS | DefensePolicyTest / EvaluationPolicy | Moyenne, admission et mentions |
| RG43 | PASS | DefenseService | Validation concurrente du PV initial, note verrouillée, approbation et anciennes versions conservées — Conventions |
| RG44 | PASS | NotificationService / OutboxMailDispatcherJob | Destinataires et deux canaux vérifiés pour offre, entretien, acceptation, convention, alertes et soutenance. La recette PFE observe douze envois, la recette autonome vérifie le renvoi après refus SMTP. |
| RG45 | PASS | AuditService | Validations, refus, corrections et rollback — Comptes, Conventions |
| RG46 | PASS | ParametreService | `academicNumericParametersArePersistedAndEditableByTheCoordinator` vérifie sur MySQL durées, plafonds, délais, rapport final, créneau et poids complémentaires. Les tests RG8 et RG42 vérifient l’effet des bornes et seuils sur les nouveaux dossiers. |
| RG47 | PASS | DashboardService | Recette Phase 6.1, même étudiant avec PFE et stage d’été signés. API et MySQL concordent sur 5 étudiants distincts pour 6 conventions et 41 inscrits. |
| RG48 | PASS | ReferentialService / DefenseService / DashboardService | Lecture et exports archivés, refus de mutation et courses MySQL de clôture avec correction, expiration, alerte de signature et rappel de rapport. |

## 1. Couverture des 7 modules et 36 fonctionnalités (F1.1–F7.5)

| Module | Fonctionnalités | Règles associées |
|---|---|---|
| M1 — Comptes, profils et sécurité | F1.1, F1.2, F1.3, F1.4, F1.5, F1.6, F1.7 | RG1–RG6, RG44, RG45 |
| M2 — Gestion des offres | F2.1, F2.2, F2.3, F2.4 | RG3, RG7–RG14, RG44, RG45 |
| M3 — Candidatures et entretiens | F3.1, F3.2, F3.3, F3.4, F3.5, F3.6 | RG6, RG15–RG24, RG44, RG45 |
| M4 — Conventions de stage | F4.1, F4.2, F4.3, F4.4, F4.5 | RG24–RG30, RG44, RG45 |
| M5 — Encadrement et suivi | F5.1, F5.2, F5.3, F5.4 | RG31–RG36, RG44 |
| M6 — Soutenances et notes | F6.1, F6.2, F6.3, F6.4, F6.5 | RG37–RG43, RG44, RG45 |
| M7 — Notifications et pilotage | F7.1, F7.2, F7.3, F7.4, F7.5 | RG6, RG44–RG48 |

---

## 2. Spécification détaillée des 48 règles de gestion (RG1–RG48)

### Module 1 — Comptes et accès (RG1–RG6)

| RG | F | Acteurs | Préconditions & Données | Comportement attendu & Contraintes d'intégrité | Erreurs & Cas limites | Tests envisagés & Statut |
|---|---|---|---|---|---|---|
| **RG1** | F1.1–F1.4 | Tous | Email non vide, format valide ; mot de passe non vide (politique minimale) | Unicité stricte de `email` (`UNIQUE`). Hachage BCrypt côté serveur avant persistance ; jamais stocké ni journalisé en clair. | `409 Conflict` si email déjà existant (insensible à la casse). Cas limites : espaces de début/fin, casse mixte (`User@Ensa.ma`). | `T-RG01` : doublon email refusé, vérification `BCryptPasswordEncoder.matches()`. **PROVISOIRE** |
| **RG2** | F1.1–F1.4 | Tous | Création de compte | Un seul rôle parmi `ETUDIANT`, `ENTREPRISE`, `ENSEIGNANT`, `COORDINATEUR` (`NOT NULL`, enum). Le tuteur d'entreprise n'est pas un 5e rôle applicatif (voir Q8). | `400 Bad Request` si rôle absent/invalide ; `403` si inscription publique tente `ENSEIGNANT` ou `COORDINATEUR`. | `T-RG02` : refus création rôle multiple ou privilège élevé. **PROVISOIRE** |
| **RG3** | F1.2, F1.6, F2.1 | ENTREPRISE, COORDINATEUR | Compte entreprise créé (`statutValidation = EN_ATTENTE`) | Connexion autorisée dès inscription (`F1.2`), mais création/soumission d'offre refusée tant que `statutValidation != VALIDEE`. | `403 Forbidden` sur `POST /offers` si entreprise `EN_ATTENTE` ou `REFUSEE`. | `T-RG03` : login OK en attente, publication bloquée puis débloquée après validation. **PROVISOIRE** |
| **RG4** | F1.1 | ETUDIANT | Filière existante, année d'étude valide, `numeroEtudiant` non vide | `numeroEtudiant` unique (`UNIQUE`, `NOT NULL`) ; rattachement obligatoire à `filiere_id` et `annee_etude` (`NOT NULL`). | `409` si numéro étudiant dupliqué ; `400` si filière inconnue ou année hors borne. | `T-RG04` : doublon numéro étudiant et filière manquante refusés. **PROVISOIRE** |
| **RG5** | F1.7 | COORDINATEUR | Compte cible existant | Désactivation (`actif = false`) bloque la connexion et invalide la session HTTP active. Suppression physique interdite si le compte est lié à au moins une candidature ou convention. | `401`/`403` à la connexion ou requête suivante d'un compte désactivé ; `409` sur suppression avec liens métier. | `T-RG05` : blocage connexion, invalidation session, refus suppression avec historique. **PROVISOIRE** |
| **RG6** | F1.3–F1.5, F3.2, F7.2–F7.4 | Tous | Session authentifiée, rôle et périmètre | Contrôle d'accès serveur systématique : étudiant (ses données), entreprise (ses offres/candidatures), enseignant (étudiants encadrés ; périmètre jury à arbitrer Q8), coordinateur (sa filière, Q5). | `403 Forbidden` sur accès direct par ID tiers (IDOR) ou hors filière. | `T-RG06` : tests négatifs d'accès croisés (horizontal et vertical). **PROVISOIRE (Q5, Q8)** |

### Module 2 — Offres de stage (RG7–RG14)

| RG | F | Acteurs | Préconditions & Données | Comportement attendu & Contraintes d'intégrité | Erreurs & Cas limites | Tests envisagés & Statut |
|---|---|---|---|---|---|---|
| **RG7** | F2.1 | ENTREPRISE | Entreprise validée ; `filiereIds` non vide (≥ 1) | Une offre appartient à une seule `entreprise_id` (`NOT NULL`) et cible 1..N filières via table d'association `offre_filiere`. | `400` si `filiereIds` vide ou contient un ID inexistant. | `T-RG07` : offre multi-filières et rejet si 0 filière. **PROVISOIRE (Q5)** |
| **RG8** | F2.1 | ENTREPRISE | `typeOffre`, `dureeMois` (ou dates début/fin) | Bornes initiales paramétrables (`RG46`) : `STAGE_INITIATION` [1..2] mois, `STAGE_ETE` [2..3] mois, `PFE` [4..6] mois. | `400` hors fourchette. Cas limites : bornes exactes (1, 2, 3, 4, 6 mois) et valeurs 0, 7. | `T-RG08` : tests aux bornes et hors bornes pour les 3 types. **PROVISOIRE (Q10)** |
| **RG9** | F2.2, F2.3 | ENTREPRISE, COORDINATEUR | Offre existante | Cycle strict : `BROUILLON -> EN_ATTENTE -> PUBLIEE -> CLOTUREE`, ou `EN_ATTENTE -> REFUSEE` (motif obligatoire, `NOT NULL`) `-> BROUILLON`. | `409 Conflict` sur transition interdite ; `400` si refus sans motif. | `T-RG09` : matrice complète des transitions valides et invalides. **PROVISOIRE** |
| **RG10** | F2.1, F2.2 | ENTREPRISE | `dateLimiteCandidature`, `dateDebutStage` | À la création, modification ou soumission : `dateLimiteCandidature > today` et `dateLimiteCandidature < dateDebutStage`. Pas d'invalidation rétroactive d'offres déjà publiées. | `400` si date limite passée ou `>= dateDebutStage`. Cas limite : `dateLimite == today` refusé. | `T-RG10` : horloge injectable, bornes `J` et `dateDebutStage`. **PROVISOIRE** |
| **RG11** | F2.4 | ETUDIANT | Catalogue consulté à date `T` | Visibilité restreinte aux offres `statut == PUBLIEE` et `dateLimiteCandidature >= today` (et éligibles ou filtrées selon catalogue). | Offres `BROUILLON`, `EN_ATTENTE`, `REFUSEE`, `CLOTUREE` ou expirées invisibles (`404`/`403` en accès direct). | `T-RG11` : filtrage catalogue et blocage accès direct offre non publiée. **PROVISOIRE** |
| **RG12** | F2.2 | ENTREPRISE | Offre `PUBLIEE`, entreprise propriétaire | Sur une offre `PUBLIEE`, seuls `descriptionComplementaire` et `dateLimiteCandidature` (toujours `< dateDebutStage`) sont modifiables. Type, durée, dates de stage et places figés. | `409` ou `400` si tentative de modifier type, durée ou date de début. | `T-RG12` : modification autorisée vs champs verrouillés refusés. **PROVISOIRE** |
| **RG13** | F2.4 | SYSTEME | Offres `PUBLIEE` | Job planifié idempotent : clôture (`CLOTUREE`) si `dateLimiteCandidature < today` OU `nbConfirmations >= nbPlaces`. | Rejeu du job sans double notification ni erreur. | `T-RG13` : horloge avancée + saturation de places. **PROVISOIRE** |
| **RG14** | F2.2 | ENTREPRISE | Offre existante | Suppression physique interdite dès qu'au moins une candidature existe ; rediriger vers clôture (`CLOTUREE`). | `409 Conflict` sur `DELETE /offers/{id}` si `count(candidatures) > 0`. | `T-RG14` : suppression OK sans candidature, refusée avec candidature. **PROVISOIRE** |

### Module 3 — Candidatures et entretiens (RG15–RG23)

| RG | F | Acteurs | Préconditions & Données | Comportement attendu & Contraintes d'intégrité | Erreurs & Cas limites | Tests envisagés & Statut |
|---|---|---|---|---|---|---|
| **RG15** | F3.1 | ETUDIANT | Couple `(etudiant_id, offre_id)` | Unicité absolue (`UNIQUE (etudiant_id, offre_id)`) même après retrait (`RETIREE`). | `409 Conflict` si l'étudiant postule une 2e fois à la même offre. | `T-RG15` : seconde candidature et re-candidature après retrait refusées. **PROVISOIRE** |
| **RG16** | F3.1 | ETUDIANT | Offre `PUBLIEE`, profil étudiant | Filière de l'étudiant présente dans `offre_filiere` ; si `typeOffre == PFE`, étudiant doit être en dernière année. | `403`/`400` si filière non admissible ou étudiant non-dernière année sur PFE. | `T-RG16` : filière incompatible et 4e année sur PFE refusés. **PROVISOIRE** |
| **RG17** | F3.1 | ETUDIANT | Nombre de candidatures actives de l'étudiant | Maximum `5` (paramètre `RG46`) candidatures simultanées aux statuts `SOUMISE`, `EN_EXAMEN`, `ENTRETIEN`. Vérification transactionnelle avec verrou sur l'étudiant. | `409` à la 6e candidature active ; autorisée si une précédente passe à `REFUSEE` ou `RETIREE`. | `T-RG17` : plafond 5, déblocage après refus/retrait, concurrence. **PROVISOIRE** |
| **RG18** | F3.3, F3.5 | ETUDIANT, ENTREPRISE | Candidature existante | Cycle : `SOUMISE -> EN_EXAMEN -> ENTRETIEN -> ACCEPTEE | REFUSEE`. Retrait (`RETIREE`) par l'étudiant autorisé avant `ACCEPTEE` (`SOUMISE`, `EN_EXAMEN`, `ENTRETIEN`). | `409` sur saut d'état (ex: `SOUMISE -> ACCEPTEE`) ou retrait après `ACCEPTEE`. | `T-RG18` : tests paramétrés de toutes les paires `(source, cible)`. **PROVISOIRE (Q3)** |
| **RG19** | F3.3 | ENTREPRISE | Passage à `REFUSEE`, `motifRefus` | Motif obligatoire (`NOT NULL` / non blanc), visible dans la vue étudiant. | `400` si motif vide lors du refus. | `T-RG19` : refus sans motif rejeté ; motif visible côté étudiant. **PROVISOIRE** |
| **RG20** | F3.3 | ENTREPRISE | Passage à `ACCEPTEE`, `offre.nbPlaces` | Le nombre de places occupées (acceptations actives/confirmées, Q4) ne doit pas dépasser `nbPlaces`. Verrou pessimiste sur l'offre. | `409` si capacité atteinte (y compris en accès concurrent). | `T-RG20` : test de concurrence à 2 threads sur la dernière place. **PROVISOIRE (Q4)** |
| **RG21** | F3.4 | ENTREPRISE | Candidature en `EN_EXAMEN` ou `ENTRETIEN` ; `dateEntretien`, lieu/visio | `dateEntretien > now` (horloge injectable). Notification interne + e-mail immédiats à l'étudiant. | `400` si date passée ou égale à `now` ; lieu et lien visio tous deux vides. | `T-RG21` : date passée refusée, notification créée. **PROVISOIRE** |
| **RG22** | F3.6 | ETUDIANT, SYSTEME | Plusieurs candidatures `ACCEPTEE` | Délai de `7` jours (`RG46`) pour confirmer une candidature ; annulation automatique (`ANNULEE`) des autres et libération des places. Expiration sans confirmation dans le délai. | `409` si délai expiré ; concurrence sur confirmation/expiration. | `T-RG22` : confirmation, annulation des autres, expiration par job. **PROVISOIRE (Q3, Q4)** |
| **RG23** | F3.6 | ETUDIANT | `(etudiant_id, typeOffre, anneeUniversitaire)` | Au plus 1 stage confirmé par étudiant, par type et par année universitaire. | `409` si déjà un stage confirmé pour ce type et cette année. | `T-RG23` : 2e confirmation même type/année refusée ; type différent autorisé. **PROVISOIRE** |

### Module 4 — Conventions de stage (RG24–RG30)

| RG | F | Acteurs | Préconditions & Données | Comportement attendu & Contraintes d'intégrité | Erreurs & Cas limites | Tests envisagés & Statut |
|---|---|---|---|---|---|---|
| **RG24** | F4.1 | ETUDIANT | Candidature confirmée | Création atomique 1:1 d'une `Convention` (`UNIQUE (candidature_id)`) dans la même transaction que la confirmation. | Rollback complet si la création de convention échoue. | `T-RG24` : atomicité confirmation + convention ; unicité 1:1. **PROVISOIRE** |
| **RG25** | F4.2 | ENTREPRISE | Convention en `BROUILLON` (ou retour refus) | Champs obligatoires avant soumission : étudiant, entreprise, tuteur désigné, période, sujet, missions ; si `gratificationPrevue == true`, `montantMensuel > 0`. | `400` si champ manquant ou gratification `<= 0` alors que prévue. | `T-RG25` : validation complète et bornes de gratification (`0`, `-100`). **PROVISOIRE** |
| **RG26** | F4.3, F4.5 | ENTREPRISE, COORDINATEUR | Convention existante | Cycle : `BROUILLON -> A_VALIDER -> VALIDEE -> SIGNEE` ; refus par coordinateur (`REFUSEE` avec motif obligatoire) ou `ANNULEE` (Q6). | `409` sur transition illicite ; `400` si refus sans motif. | `T-RG26` : matrice de transitions convention. **PROVISOIRE (Q6)** |
| **RG27** | F4.3, F4.5 | COORDINATEUR | `dateDebutStage` | Validation impossible après `dateDebutStage` ; aucun démarrage effectif de stage sans statut `SIGNEE`. | `409`/`400` si `today >= dateDebutStage` lors de la validation. | `T-RG27` : contrôle date avant début et blocage démarrage sans signature. **PROVISOIRE** |
| **RG28** | F4.5, F7.1 | SYSTEME | Conventions non `SIGNEE` à `J-7` | Job quotidien idempotent : alerte coordinateur à `dateDebutStage - 7 jours` (paramètre `RG46`). | Pas de doublon d'alerte lors des rejeux du job. | `T-RG28` : simulation à `J-7` et idempotence. **PROVISOIRE** |
| **RG29** | F4.5 | ENTREPRISE, COORDINATEUR | Convention `SIGNEE` | Immuabilité stricte de la convention signée ; toute modification passe par un `Avenant` versionné et validé. | `409` sur `PUT/PATCH` direct d'une convention `SIGNEE`. | `T-RG29` : modification directe bloquée, création d'avenant autorisée. **PROVISOIRE (Q6)** |
| **RG30** | F4.4 | COORDINATEUR, ETUDIANT, ENTREPRISE | Convention `VALIDEE` (ou `SIGNEE`) | Génération PDF PDFBox depuis la version validée ; numéro unique `CONV-ANNEE-NNNN` (`UNIQUE`). | `409` si génération demandée avant `VALIDEE`. | `T-RG30` : format `CONV-YYYY-0001`, unicité et contenu PDF non vide. **PROVISOIRE (Q10, Q12)** |

### Module 5 — Encadrement et suivi (RG31–RG36)

| RG | F | Acteurs | Préconditions & Données | Comportement attendu & Contraintes d'intégrité | Erreurs & Cas limites | Tests envisagés & Statut |
|---|---|---|---|---|---|---|
| **RG31** | F5.1 | COORDINATEUR | Stage avec convention `SIGNEE` | Exactement 1 encadrant pédagogique (`enseignant_id`) et 1 tuteur entreprise (`tuteur_id`). | `409` si affectation avant signature ou double affectation sans remplacement explicite. | `T-RG31` : unicité encadrant/tuteur par stage signé. **PROVISOIRE (Q7)** |
| **RG32** | F5.1 | COORDINATEUR | `(enseignant_id, anneeUniversitaire)` | Maximum `8` étudiants encadrés par enseignant et année universitaire (paramètre `RG46`). Verrou sur l'enseignant. | `409` à la 9e affectation (y compris en concurrence). | `T-RG32` : plafond 8, concurrence à 2 affectations simultanées. **PROVISOIRE** |
| **RG33** | F5.2, F7.1 | ETUDIANT, SYSTEME | Stage en cours, fréquence `15` jours (`RG46`) | Dépôt d'un rapport d'avancement au moins tous les 15 jours ; en cas de retard, alerte envoyée à l'étudiant et à l'encadrant. | Job idempotent de détection de retard. | `T-RG33` : dépassement des 15 jours déclenche alertes étudiant + encadrant. **PROVISOIRE** |
| **RG34** | F5.2 | ETUDIANT | `dateDebutStage`, `dateFinStage` | Dépôt autorisé uniquement dans `[dateDebutStage, dateFinStage + 15 jours]` (paramètre `RG46`). | `400`/`409` avant début ou après `dateFin + 15j`. | `T-RG34` : bornes exactes `dateDebut`, `dateFin + 15j`, `dateFin + 16j`. **PROVISOIRE** |
| **RG35** | F5.3 | ENSEIGNANT, TUTEUR (via ENTREPRISE) | Rapport d'avancement | Chaque commentaire est horodaté côté serveur (`createdAt`) et non supprimable (`DELETE` interdit). | `405`/`403` sur suppression de commentaire. | `T-RG35` : horodatage serveur et refus suppression. **PROVISOIRE (Q8)** |
| **RG36** | F5.4 | ENTREPRISE (tuteur) | `today > dateFinStage`, grille de critères | Une seule évaluation tuteur par stage (`UNIQUE (stage_id)`), possible uniquement après `dateFinStage` ; chaque critère noté dans `[0, 20]`. | `409` avant fin de stage ou en double ; `400` si note `< 0` ou `> 20`. | `T-RG36` : blocage avant fin, unicité, bornes `[0, 20]`. **PROVISOIRE (Q9)** |

### Module 6 — Soutenances et notes (RG37–RG43)

| RG | F | Acteurs | Préconditions & Données | Comportement attendu & Contraintes d'intégrité | Erreurs & Cas limites | Tests envisagés & Statut |
|---|---|---|---|---|---|---|
| **RG37** | F6.1–F6.5 | COORDINATEUR | Type de stage | Seuls les stages `PFE` donnent lieu à une soutenance ; les autres types sont validés sur la base de l'évaluation du tuteur. | `409` si tentative de planifier une soutenance pour `STAGE_INITIATION` ou `STAGE_ETE`. | `T-RG37` : rejet soutenance hors PFE. **PROVISOIRE** |
| **RG38** | F6.1, F6.3 | ETUDIANT, COORDINATEUR | Fichier PDF `<= 20 Mo` (`RG46`) | Rapport final PDF valide (en-tête `%PDF`, taille `<= 20 Mo`) déposé avant planification ; soutenance planifiée après `dateFinStage`. | `400` si non-PDF ou `> 20 Mo` ; `409` si planification sans rapport ou avant fin de stage. | `T-RG38` : validation MIME/taille PDF et prérequis de planification. **PROVISOIRE** |
| **RG39** | F6.2 | COORDINATEUR | 3 enseignants | Jury composé d'exactement `3` enseignants distincts, dont obligatoirement l'encadrant du stage. | `400`/`409` si taille != 3, doublon enseignant ou absence de l'encadrant. | `T-RG39` : vérification cardinalité 3, unicité et présence encadrant. **PROVISOIRE** |
| **RG40** | F6.3 | COORDINATEUR | Créneau `[debut, debut + 45 min[`, salle, 3 jurés | Aucun chevauchement d'intervalle sur la salle ni sur aucun des 3 enseignants (verrouillage dans un ordre déterministe). Créneaux adjacents autorisés. | `409 Conflict` sur chevauchement partiel ; `200`/`201` sur créneau contigu. | `T-RG40` : intervalles adjacents vs chevauchants, test concurrent. **PROVISOIRE** |
| **RG41** | F6.5 | ENSEIGNANT (jury), SYSTEME | Notes jury `[0,20]`, évaluation tuteur `[0,20]` | PFE : `0.60 * moyenne(3 notes jury) + 0.40 * noteTuteur` (pondérations `RG46`). Autres stages : `noteTuteur`. | `400` si note hors `[0,20]` ; calcul bloqué si notes incomplètes. | `T-RG41` : exemple `12,14,16` + tuteur `15` → `14.4` ; hors PFE. **PROVISOIRE (Q9)** |
| **RG42** | F6.5 | SYSTEME | Note finale calculée | Admis si `note >= 10` (`RG46`). Mentions : `[10,12[` Passable, `[12,14[` Assez bien, `[14,16[` Bien, `[16,20]` Très bien ; `< 10` Ajourné. | Bornes exactes : `9.99`, `10.00`, `11.99`, `12.00`, `13.99`, `14.00`, `15.99`, `16.00`, `20.00`. | `T-RG42` : tests aux bornes exactes des mentions. **PROVISOIRE** |
| **RG43** | F6.5 | COORDINATEUR, ENSEIGNANT | PV validé | Verrouillage des notes après validation du PV (`pvValide = true`). Modification ultérieure uniquement via `DemandeCorrectionNote` motivée et validée. | `409` sur modification directe d'une note après PV validé. | `T-RG43` : verrouillage post-PV et workflow de demande motivée. **PROVISOIRE** |

### Module 7 — Règles transversales (RG44–RG48)

| RG | F | Acteurs | Préconditions & Données | Comportement attendu & Contraintes d'intégrité | Erreurs & Cas limites | Tests envisagés & Statut |
|---|---|---|---|---|---|---|
| **RG44** | F7.1, F3.4, F6.4 | SYSTEME | Événement métier important | Création d'une notification interne + mise en file (Outbox) d'envoi e-mail. Échec SMTP journalisé sans annuler la transaction métier ; reprise idempotente. | Panne SMTP ne bloque pas l'acceptation/validation métier. | `T-RG44` : simulation échec SMTP et déduplication Outbox. **PROVISOIRE (Q12)** |
| **RG45** | F7.5, F1.6, F2.3, F4.3 | COORDINATEUR, SYSTEME | Toute validation ou refus | Enregistrement immuable dans `historique_validation` : auteur (`qui`), horodatage (`quand`), entité/ID, décision, motif (`pourquoi`). | Aucune validation/refus sans trace d'audit. | `T-RG45` : vérification trace sur validation entreprise, offre, convention, PV. **PROVISOIRE** |
| **RG46** | Admin/Paramètres | COORDINATEUR | Clé de paramètre, valeur numérique | Aucune constante métier codée en dur ; lecture dynamique depuis `parametre_config`. Validation de cohérence lors de la mise à jour (ex: min <= max, somme pondérations = 1.00). | `400` si valeur négative, min > max ou somme pondérations != 1. | `T-RG46` : modification d'un paramètre et vérification de son effet immédiat. **PROVISOIRE (Q11)** |
| **RG47** | F7.3 | COORDINATEUR | `filiere_id`, `annee_id` | Taux de placement = `nb étudiants distincts avec convention SIGNEE / nb étudiants de la filière` pour l'année sélectionnée. | Si dénominateur = `0`, retourner `null` / "Non applicable" sans division par zéro. | `T-RG47` : étudiant avec 2 conventions compté 1 fois ; dénominateur nul. **PROVISOIRE** |
| **RG48** | F7.3–F7.5 | COORDINATEUR | Année universitaire clôturée (`cloturee = true`) | Passage en lecture seule stricte de toutes les données rattachées à l'année clôturée ; consultation et export conservés. | `409`/`403` sur toute mutation (création, modification, suppression) d'une donnée d'année clôturée. | `T-RG48` : tentative de mutation sur année archivée refusée. **PROVISOIRE** |
## Extensions de la Phase 8.2

Les identifiants EXT suivent les évolutions approuvées séparément du catalogue de 84 exigences. Les preuves historiques de la Phase 8.1.1 sont conservées. Le [rapport 8.2](../reports/PHASE_08_02_REPORT.md) précise la couverture et le statut de la non-régression.

| Extension | Exigences liées | Preuve de recette principale |
|---|---|---|
| EXT-01 | RG2, RG5, RG6, RG45 | CLI sur filière QA82, remplacement, verrou concurrent, révocation HTTP. |
| EXT-02 | F1.1, F1.4, F1.6, RG1, RG5, RG6, RG44, RG45 | `scripts/qa/phase82/student-validation.mjs` et tests des comptes. |
| EXT-03 | F1.2, F1.6, F2.1–F2.4, RG4, RG6, RG11, RG16, RG45 | `scripts/qa/phase82/recruitment-tracks.mjs` et décision simultanée sur deux filières. |
| EXT-04 | F3.3–F3.4, RG18, RG20, RG21, RG44 | `scripts/qa/phase82/interviews.mjs` et tests de recrutement. |
| EXT-05 | F4.3–F4.5, RG6, RG27, RG30, RG31, RG45, RG48 | `scripts/qa/phase82/convention-approvals.mjs`, Playwright et tests du circuit manuel. |
| EXT-06 | F7.2–F7.4, RG6, RG47, RG48 | Oracle SQL et contrôle HTTP des tableaux de bord, plus filtre Playwright. |
