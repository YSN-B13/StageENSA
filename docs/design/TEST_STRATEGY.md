# Stratégie de tests — StageENSA

> `mvnw clean verify` exécute les tests Java isolés. Le profil `mysql-integration` active Failsafe sur `stageensa_test`. Les commandes frontend, navigateur et Docker Compose figurent dans le [README](../../README.md).

## 1. Niveaux de vérification

1. **Tests unitaires & règles métier (JUnit 5) :**
   - Durées (`RG8`), dates (`RG10`, `RG21`, `RG27`, `RG34`, `RG36`), calculs `BigDecimal` et mentions (`RG41`, `RG42`), échappement CSV anti-injection de formule (`F7.4`), validation PDF (`NFR-02`).
   - Tests paramétrés (`@ParameterizedTest`) des 3 machines à états (`Offre`, `Candidature`, `Convention`) couvrant toutes les paires valides et invalides (`RG9`, `RG18`, `RG26`).
2. **Tests de sécurité et permissions (Spring Test / MockMvc) :**
   - Matrice négative : anonyme (`401`), rôle interdit (`403`), accès horizontal IDOR (`403`), compte désactivé (`401`/`403`), CSRF manquant (`403`), année clôturée (`409`).
3. **Tests d'intégration MySQL & transactionnels (JUnit 5 sur la base dédiée `stageensa_test`) :**
   - Contraintes SQL (`UNIQUE`, `CHECK`, `FK`), rollback sur exception, génération séquentielle `CONV-ANNEE-NNNN`, requêtes d'agrégation dashboard (`RG47`), idempotence des jobs `@Scheduled` avec `ClockProvider` injectable.
4. **Tests de concurrence multi-threads (`ExecutorService` + `CountDownLatch`) :**
   - `T-RG15` / `T-RG17` : 2 candidatures simultanées sur même offre / 6e candidature active.
   - `T-RG20` : 2 acceptations simultanées sur la dernière place.
   - `T-RG22` / `T-RG24` : confirmation simultanée + création atomique de convention.
   - `T-RG32` : 2 affectations simultanées à la 8e place d'un encadrant.
   - `T-RG40` : planification simultanée de 2 soutenances sur la même salle ou le même enseignant.
5. **Tests API REST sur Tomcat :**
   - Scénarios positifs et négatifs sur le JAR Spring Boot ou son image Compose.
6. **Tests End-to-End navigateur :**
   - 4 parcours complets (`ETUDIANT`, `ENTREPRISE`, `ENSEIGNANT`, `COORDINATEUR`), cycle PFE complet (jusqu'au PV) et cycle hors PFE (validation par évaluation tuteur), génération PDF et exports CSV.

## 2. Matrice de correspondance RG1–RG48 → Cas de tests envisagés

- **Module 1 :** `T-RG01` (unicité email + BCrypt), `T-RG02` (rôle unique), `T-RG03` (entreprise en attente), `T-RG04` (filière + année + numéro unique), `T-RG05` (désactivation + non-suppression), `T-RG06` (isolation IDOR/filière).
- **Module 2 :** `T-RG07` (multi-filières), `T-RG08` (bornes durées), `T-RG09` (transitions offre), `T-RG10` (dates offre), `T-RG11` (visibilité catalogue), `T-RG12` (édition offre publiée), `T-RG13` (clôture auto), `T-RG14` (protection suppression).
- **Module 3 :** `T-RG15` (unicité candidature), `T-RG16` (éligibilité filière/PFE), `T-RG17` (plafond 5), `T-RG18` (transitions candidature), `T-RG19` (motif refus), `T-RG20` (capacité places), `T-RG21` (entretien futur + notif), `T-RG22` (confirmation 7j / expiration), `T-RG23` (1 stage par type/an).
- **Module 4 :** `T-RG24` (convention 1:1 atomique), `T-RG25` (champs + gratification), `T-RG26` (transitions convention), `T-RG27` (validation/signature avant début), `T-RG28` (alerte J-7), `T-RG29` (immuabilité + avenant), `T-RG30` (PDF + `CONV-ANNEE-NNNN`).
- **Module 5 :** `T-RG31` (1 encadrant + 1 tuteur), `T-RG32` (plafond 8), `T-RG33` (rappel 15j), `T-RG34` (fenêtre dépôt), `T-RG35` (commentaires immuables), `T-RG36` (évaluation tuteur unique post-fin).
- **Module 6 :** `T-RG37` (soutenance PFE uniquement), `T-RG38` (rapport final `<= 20 Mo` avant planning), `T-RG39` (jury 3 enseignants dont encadrant), `T-RG40` (créneau 45 min sans conflit), `T-RG41` (formule 60/40 vs tuteur), `T-RG42` (seuils 10/12/14/16), `T-RG43` (verrouillage PV + demande correction).
- **Module 7 :** `T-RG44` (outbox notif/mail), `T-RG45` (historique validations), `T-RG46` (paramètres dynamiques), `T-RG47` (taux de placement), `T-RG48` (archive lecture seule).

## 3. Jeu de données fictives de démonstration (PDF p.10)

Prévu en Phase 5 (script SQL / seed reproductible, données 100 % fictives) :
- **≥ 30 étudiants** répartis sur plusieurs filières et années (dont dernière année pour PFE).
- **≥ 10 entreprises** (majoritairement validées, 1–2 en attente/refusées pour démonstration `F1.6`).
- **≥ 25 offres** couvrant `STAGE_INITIATION`, `STAGE_ETE`, `PFE` et tous les statuts.
- **≥ 60 candidatures** réparties sur tous les statuts (`SOUMISE` à `CONFIRMEE`/`EXPIREE`), avec conventions, rapports, évaluations et soutenances PFE complètes.
