# Modèle de données logique (MySQL 26.10.0) — StageENSA

> MySQL 26.10.0, moteur InnoDB, encodage `utf8mb4` et collation `utf8mb4_unicode_ci`. Les migrations versionnées dans `backend/src/main/resources/db/migration/` font foi pour le schéma physique. Flyway les applique sur une base vierge. Hibernate valide le résultat. Le modèle logique ci-dessous documente la conception.
>
> Pour une base v7 existante, appliquer le [contrôle et le baseline explicite](../../README.md#reprise-dune-base-v7) sur une copie avec son répertoire de documents.

## 1. Conventions et stratégie globale

- **Clés primaires :** `BIGINT UNSIGNED AUTO_INCREMENT` (`id`) sur toutes les tables.
- **Horodatage :** `DATETIME(6)` en UTC (`created_at`, `updated_at`).
- **Enums :** `VARCHAR(32)` persistés sous forme de chaînes lisibles (`@Enumerated(EnumType.STRING)`) + contraintes `CHECK` MySQL.
- **Montants et notes :** `DECIMAL(10,2)` pour gratifications, `DECIMAL(5,2)` pour notes et pondérations.
- **Suppression :** Aucune suppression physique sur les comptes liés (`RG5`), offres avec candidatures (`RG14`), commentaires (`RG35`), historiques (`RG45`) ou données d'années clôturées (`RG48`).

---

## 2. Entités par module

### Module 1 & Référentiels académiques
1. **`filiere`** : `id` PK, `code VARCHAR(20) UNIQUE NOT NULL`, `libelle VARCHAR(120) NOT NULL`, `actif BOOLEAN NOT NULL DEFAULT TRUE`.
2. **`annee_universitaire`** : `id` PK, `libelle VARCHAR(20) UNIQUE NOT NULL` (ex: `2026-2027`), `date_debut DATE NOT NULL`, `date_fin DATE NOT NULL`, `active BOOLEAN NOT NULL`, `cloturee BOOLEAN NOT NULL DEFAULT FALSE`, `cloturee_at DATETIME(6)`. `CHECK (date_debut < date_fin)`.
3. **`salle`** : `id` PK, `code VARCHAR(30) UNIQUE NOT NULL`, `batiment VARCHAR(60)`, `capacite INT UNSIGNED NOT NULL CHECK (capacite > 0)`, `disponible BOOLEAN NOT NULL DEFAULT TRUE`.
4. **`compte`** : `id` PK, `email VARCHAR(190) UNIQUE NOT NULL`, `password_hash VARCHAR(100) NOT NULL` (BCrypt), `role VARCHAR(20) NOT NULL CHECK (role IN ('ETUDIANT','ENTREPRISE','ENSEIGNANT','COORDINATEUR'))`, `nom VARCHAR(80) NOT NULL`, `prenom VARCHAR(80) NOT NULL`, `telephone VARCHAR(30)`, `actif BOOLEAN NOT NULL DEFAULT TRUE`, `created_at`, `updated_at`.
5. **`etudiant`** (`1:1` avec `compte`) : `id` PK, `compte_id BIGINT UNSIGNED UNIQUE NOT NULL FK -> compte(id)`, `numero_etudiant VARCHAR(40) UNIQUE NOT NULL`, `filiere_id BIGINT UNSIGNED NOT NULL FK -> filiere(id)`, `annee_etude TINYINT UNSIGNED NOT NULL CHECK (annee_etude BETWEEN 1 AND 5)`, `est_derniere_annee BOOLEAN NOT NULL`, `annee_universitaire_id BIGINT UNSIGNED NOT NULL FK -> annee_universitaire(id)`, `cv_path VARCHAR(255)`, `liens_pro VARCHAR(500)`. Index `(filiere_id, annee_universitaire_id)`.
6. **`entreprise`** (`1:1` avec `compte`) : `id` PK, `compte_id BIGINT UNSIGNED UNIQUE NOT NULL FK -> compte(id)`, `raison_sociale VARCHAR(150) NOT NULL`, `secteur VARCHAR(100) NOT NULL`, `ville VARCHAR(80) NOT NULL`, `responsable_nom VARCHAR(120) NOT NULL`, `statut_validation VARCHAR(20) NOT NULL CHECK (statut_validation IN ('EN_ATTENTE','VALIDEE','REFUSEE'))`, `motif_refus VARCHAR(500)`. Index `(statut_validation, secteur, ville)`.
7. **`enseignant`** (`1:1` avec `compte`) : `id` PK, `compte_id BIGINT UNSIGNED UNIQUE NOT NULL FK -> compte(id)`, `specialite VARCHAR(120)`, `departement VARCHAR(120)`.
8. **`coordinateur`** (`1:1` avec `compte`) : `id` PK, `compte_id BIGINT UNSIGNED UNIQUE NOT NULL FK -> compte(id)`, `filiere_id BIGINT UNSIGNED NOT NULL FK -> filiere(id)`.
9. **`tuteur`** (`N:1` avec `entreprise`, rattaché à l'entreprise sans 5e rôle) : `id` PK, `entreprise_id BIGINT UNSIGNED NOT NULL FK -> entreprise(id)`, `nom VARCHAR(80) NOT NULL`, `prenom VARCHAR(80) NOT NULL`, `email VARCHAR(190) NOT NULL`, `fonction VARCHAR(100)`, `telephone VARCHAR(30)`. `UNIQUE (entreprise_id, email)`.
10. **`competence`** : `id` PK, `libelle VARCHAR(80) UNIQUE NOT NULL`.
11. **`etudiant_competence`** (M:N) : `(etudiant_id, competence_id)` PK composite, FK vers `etudiant` et `competence`.

### Module 2 — Offres
12. **`offre`** : `id` PK, `entreprise_id BIGINT UNSIGNED NOT NULL FK -> entreprise(id)`, `annee_universitaire_id BIGINT UNSIGNED NOT NULL FK -> annee_universitaire(id)`, `titre VARCHAR(180) NOT NULL`, `description TEXT NOT NULL`, `description_complementaire TEXT`, `type_offre VARCHAR(20) NOT NULL CHECK (type_offre IN ('STAGE_INITIATION','STAGE_ETE','PFE'))`, `duree_mois TINYINT UNSIGNED NOT NULL CHECK (duree_mois > 0)`, `date_debut DATE NOT NULL`, `date_fin DATE NOT NULL`, `lieu VARCHAR(120) NOT NULL`, `nb_places INT UNSIGNED NOT NULL CHECK (nb_places > 0)`, `date_limite DATE NOT NULL`, `statut VARCHAR(20) NOT NULL CHECK (statut IN ('BROUILLON','EN_ATTENTE','PUBLIEE','REFUSEE','CLOTUREE'))`, `motif_refus VARCHAR(500)`. `CHECK (date_debut < date_fin AND date_limite < date_debut)`. Index `(statut, date_limite, type_offre, lieu)`.
13. **`offre_filiere`** (M:N, `RG7`) : `(offre_id, filiere_id)` PK composite, FK vers `offre` et `filiere`.
14. **`offre_competence`** (M:N) : `(offre_id, competence_id)` PK composite, FK vers `offre` et `competence`.

### Module 3 — Candidatures et entretiens
15. **`candidature`** : `id` PK, `etudiant_id BIGINT UNSIGNED NOT NULL FK -> etudiant(id)`, `offre_id BIGINT UNSIGNED NOT NULL FK -> offre(id)`, `annee_universitaire_id BIGINT UNSIGNED NOT NULL FK -> annee_universitaire(id)`, `statut VARCHAR(20) NOT NULL CHECK (statut IN ('SOUMISE','EN_EXAMEN','ENTRETIEN','ACCEPTEE','CONFIRMEE','REFUSEE','RETIREE','ANNULEE','EXPIREE'))`, `lettre_motivation TEXT`, `message TEXT`, `cv_path VARCHAR(255) NOT NULL`, `motif_refus VARCHAR(500)`, `accepted_at DATETIME(6)`, `confirmation_deadline DATETIME(6)`, `confirmed_at DATETIME(6)`. `UNIQUE (etudiant_id, offre_id)` (`RG15`). Index `(etudiant_id, statut)`, `(offre_id, statut)`.
16. **`entretien`** (`N:1` ou `1:1` avec `candidature`) : `id` PK, `candidature_id BIGINT UNSIGNED NOT NULL FK -> candidature(id)`, `date_heure DATETIME(6) NOT NULL`, `modalite VARCHAR(20) NOT NULL CHECK (modalite IN ('PRESENTIEL','VISIO'))`, `lieu_ou_lien VARCHAR(255) NOT NULL`.

### Module 4 — Conventions et avenants
17. **`convention`** : `id` PK, `candidature_id BIGINT UNSIGNED UNIQUE NOT NULL FK -> candidature(id)` (`RG24`), `numero VARCHAR(30) UNIQUE` (`CONV-ANNEE-NNNN`, `RG30`), `tuteur_id BIGINT UNSIGNED FK -> tuteur(id)`, `encadrant_id BIGINT UNSIGNED FK -> enseignant(id)` (`RG31`), `sujet VARCHAR(255)`, `missions TEXT`, `date_debut DATE NOT NULL`, `date_fin DATE NOT NULL`, `gratification_prevue BOOLEAN NOT NULL DEFAULT FALSE`, `montant_mensuel DECIMAL(10,2) CHECK (montant_mensuel IS NULL OR montant_mensuel > 0)` (`RG25`), `statut VARCHAR(20) NOT NULL CHECK (statut IN ('BROUILLON','A_VALIDER','VALIDEE','SIGNEE','REFUSEE','ANNULEE'))`, `motif_refus VARCHAR(500)`, `pdf_path VARCHAR(255)`, `signed_pdf_path VARCHAR(255)`, `signed_at DATETIME(6)`. Index `(statut, date_debut)`, `(encadrant_id)`.
18. **`avenant_convention`** (`N:1` avec `convention`, `RG29`) : `id` PK, `convention_id BIGINT UNSIGNED NOT NULL FK -> convention(id)`, `numero_avenant INT UNSIGNED NOT NULL`, `objet VARCHAR(255) NOT NULL`, `details TEXT NOT NULL`, `statut VARCHAR(20) NOT NULL CHECK (statut IN ('BROUILLON','A_VALIDER','VALIDEE','REFUSEE'))`, `motif_refus VARCHAR(500)`, `UNIQUE (convention_id, numero_avenant)`.

### Module 5 — Suivi et évaluation
19. **`rapport_avancement`** : `id` PK, `convention_id BIGINT UNSIGNED NOT NULL FK -> convention(id)`, `titre VARCHAR(180) NOT NULL`, `fichier_path VARCHAR(255) NOT NULL`, `resume TEXT`, `depose_at DATETIME(6) NOT NULL`. Index `(convention_id, depose_at)`.
20. **`commentaire_rapport`** : `id` PK, `rapport_id BIGINT UNSIGNED NOT NULL FK -> rapport_avancement(id)`, `auteur_compte_id BIGINT UNSIGNED NOT NULL FK -> compte(id)`, `contenu TEXT NOT NULL`, `created_at DATETIME(6) NOT NULL`. (Pas de suppression, `RG35`).
21. **`critere_evaluation`** : `id` PK, `libelle VARCHAR(120) UNIQUE NOT NULL`, `actif BOOLEAN NOT NULL DEFAULT TRUE`.
22. **`evaluation_tuteur`** : `id` PK, `convention_id BIGINT UNSIGNED UNIQUE NOT NULL FK -> convention(id)` (`RG36`), `tuteur_id BIGINT UNSIGNED NOT NULL FK -> tuteur(id)`, `commentaire_general TEXT`, `note_moyenne DECIMAL(5,2) NOT NULL CHECK (note_moyenne BETWEEN 0 AND 20)`, `evaluee_at DATETIME(6) NOT NULL`.
23. **`note_critere_tuteur`** : `id` PK, `evaluation_id BIGINT UNSIGNED NOT NULL FK -> evaluation_tuteur(id)`, `critere_id BIGINT UNSIGNED NOT NULL FK -> critere_evaluation(id)`, `note DECIMAL(5,2) NOT NULL CHECK (note BETWEEN 0 AND 20)`, `UNIQUE (evaluation_id, critere_id)`.

### Module 6 — Soutenances et notes
24. **`rapport_final`** : clé primaire `convention_id`, auteur, chemin privé, nom d’origine et date du dépôt.
25. **`soutenance`** : une ligne par rapport final, avec salle, début, fin, poids du jury et seuil d’admission. Index sur la salle et l’intervalle.
26. **`membre_jury`** : clé composée `(soutenance_id, enseignant_id)`, fonction unique par soutenance, note décimale sur 20 et date de saisie.
27. **`proces_verbal`** : clé composée `(soutenance_id, version)`, auteur et date de validation, notes, décision et PDF conservé en base.
28. **`demande_correction_note`** : juré, auteur, version du PV concernée, ancienne et nouvelle notes, motif, décision et décideur. États `A_TRAITER`, `APPROUVEE` et `REFUSEE`. Le [DDL Phase 5](../../backend/src/main/resources/db/migration/V5__schema.sql) fait référence.

### Module 7 — Transversal (Notifications, Audit, Paramètres)
28. **`notification`** : `id` PK, `destinataire_compte_id BIGINT UNSIGNED NOT NULL FK -> compte(id)`, `type_evenement VARCHAR(50) NOT NULL`, `titre VARCHAR(180) NOT NULL`, `message TEXT NOT NULL`, `lu BOOLEAN NOT NULL DEFAULT FALSE`, `created_at DATETIME(6) NOT NULL`. Index `(destinataire_compte_id, lu, created_at)`.
29. **`notification_outbox`** (e-mails, `RG44`) : `id` PK, `dedup_key VARCHAR(120) UNIQUE`, `destinataire_email VARCHAR(190) NOT NULL`, `sujet VARCHAR(200) NOT NULL`, `corps TEXT NOT NULL`, `statut VARCHAR(20) NOT NULL CHECK (statut IN ('EN_ATTENTE','ENVOYEE','ECHEC'))`, `tentatives INT UNSIGNED NOT NULL DEFAULT 0`, `last_error VARCHAR(500)`, `created_at DATETIME(6) NOT NULL`, `sent_at DATETIME(6)`.
30. **`historique_validation`** (`RG45`) : `id` PK, `entite_type VARCHAR(40) NOT NULL`, `entite_id BIGINT UNSIGNED NOT NULL`, `decision VARCHAR(30) NOT NULL`, `motif VARCHAR(500)`, `auteur_compte_id BIGINT UNSIGNED NOT NULL FK -> compte(id)`, `created_at DATETIME(6) NOT NULL`. Index `(entite_type, entite_id, created_at)`.
31. **`parametre_config`** (`RG46`) : `cle VARCHAR(60) PK`, `valeur_numerique DECIMAL(10,2) NOT NULL`, `unite VARCHAR(30) NOT NULL`, `description VARCHAR(255) NOT NULL`, `updated_by BIGINT UNSIGNED FK -> compte(id)`, `updated_at DATETIME(6) NOT NULL`.

---

## 3. Invariants DB vs Transactions métier et Concurrence

| Scénario concurrent | Protection DB | Stratégie transactionnelle (`JpaTransactionManager` + MySQL `InnoDB`) |
|---|---|---|
| 2 candidatures simultanées même étudiant/offre (`RG15`) | `UNIQUE (etudiant_id, offre_id)` | Transaction `READ_COMMITTED` + interception `DataIntegrityViolationException` → `409 Conflict`. |
| Dépassement plafond 5 candidatures actives (`RG17`) | Impossible par `UNIQUE` seul | Verrou pessimiste `SELECT ... FOR UPDATE` sur `etudiant` avant `COUNT` des actives et `INSERT`. |
| Acceptation de la dernière place (`RG20`) | `CHECK (nb_places > 0)` | Verrou pessimiste `FOR UPDATE` sur `offre` avant comptage `ACCEPTEE + CONFIRMEE` et passage à `ACCEPTEE`. |
| Confirmation simultanée de plusieurs stages (`RG22`, `RG23`, `RG24`) | `UNIQUE (candidature_id)` sur `convention` | Verrou pessimiste sur `etudiant`, puis sur les offres concernées (triées par `offre.id` croissant pour éviter deadlock), annulation des autres + création atomique de `convention`. |
| Attribution concurrente d'un encadrant (`RG32`) | — | Verrou pessimiste `FOR UPDATE` sur `enseignant` avant `COUNT` des stages de l'année et affectation. |
| Planification concurrente de soutenances (`RG40`) | `UNIQUE (soutenance_id, enseignant_id)` | Verrou pessimiste dans un ordre déterministe (`salle` puis les 3 `enseignant` triés par `id` croissant) avant contrôle de chevauchement `[debut, fin[`. |
## Migrations de la Phase 8.2

| Version | Évolution et reprise |
|---|---|
| V8 | Journal des nominations et sérialisation des opérations du CLI local. |
| V9 | Statut de validation étudiant et historique. Les comptes antérieurs gardent leurs droits sans décision nominative ajoutée. |
| V10 | Autorisations par entreprise et filière, décisions par offre, révision et filière. Les données rétrocompatibles sont marquées `HERITEE`. |
| V11 | État et révision du rendez-vous, journal des modifications. Aucune réalisation ou absence historique n’est attribuée. |
| V12 | Versions du PDF avec empreinte, approbations uniques par version et rôle, identification de la version associée au dépôt manuel. Les PDF déjà validés sont conservés en version 1. |
