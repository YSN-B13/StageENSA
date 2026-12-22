-- Phase 3. Sur la même base StageENSA que schema-v1.sql.
CREATE TABLE IF NOT EXISTS offre (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    entreprise_id BIGINT UNSIGNED NOT NULL,
    annee_universitaire_id BIGINT UNSIGNED NOT NULL,
    titre VARCHAR(180) NOT NULL,
    description VARCHAR(6000) NOT NULL,
    description_complementaire VARCHAR(4000),
    type_offre VARCHAR(20) NOT NULL,
    duree_mois INT NOT NULL,
    date_debut DATE NOT NULL,
    date_fin DATE NOT NULL,
    lieu VARCHAR(120) NOT NULL,
    ville VARCHAR(80) NOT NULL,
    nb_places INT NOT NULL,
    date_limite DATE NOT NULL,
    statut VARCHAR(20) NOT NULL,
    motif_refus VARCHAR(500),
    revision_soumission INT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    UNIQUE KEY uk_offre_annee_type (id, annee_universitaire_id, type_offre),
    KEY idx_offre_catalogue (statut, date_limite, type_offre, ville),
    KEY idx_offre_entreprise (entreprise_id, statut),
    CONSTRAINT fk_offre_entreprise FOREIGN KEY (entreprise_id) REFERENCES entreprise(id),
    CONSTRAINT fk_offre_annee FOREIGN KEY (annee_universitaire_id) REFERENCES annee_universitaire(id),
    CONSTRAINT chk_offre_etat CHECK (statut IN ('BROUILLON','EN_ATTENTE','PUBLIEE','REFUSEE','CLOTUREE')),
    CONSTRAINT chk_offre_dates CHECK (date_limite < date_debut AND date_debut < date_fin),
    CONSTRAINT chk_offre_places CHECK (nb_places > 0),
    CONSTRAINT chk_offre_type_duree CHECK (
        (type_offre = 'STAGE_INITIATION' AND duree_mois BETWEEN 1 AND 2) OR
        (type_offre = 'STAGE_ETE' AND duree_mois BETWEEN 2 AND 3) OR
        (type_offre = 'PFE' AND duree_mois BETWEEN 4 AND 6))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS offre_filiere (
    offre_id BIGINT UNSIGNED NOT NULL,
    filiere_id BIGINT UNSIGNED NOT NULL,
    PRIMARY KEY (offre_id, filiere_id),
    KEY idx_offre_filiere_inverse (filiere_id, offre_id),
    CONSTRAINT fk_of_offre FOREIGN KEY (offre_id) REFERENCES offre(id) ON DELETE CASCADE,
    CONSTRAINT fk_of_filiere FOREIGN KEY (filiere_id) REFERENCES filiere(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS offre_competence (
    offre_id BIGINT UNSIGNED NOT NULL,
    competence_id BIGINT UNSIGNED NOT NULL,
    PRIMARY KEY (offre_id, competence_id),
    KEY idx_offre_competence_inverse (competence_id, offre_id),
    CONSTRAINT fk_oc_offre FOREIGN KEY (offre_id) REFERENCES offre(id) ON DELETE CASCADE,
    CONSTRAINT fk_oc_competence FOREIGN KEY (competence_id) REFERENCES competence(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS candidature (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    etudiant_id BIGINT UNSIGNED NOT NULL,
    offre_id BIGINT UNSIGNED NOT NULL,
    inscription_id BIGINT UNSIGNED NOT NULL,
    annee_universitaire_id BIGINT UNSIGNED NOT NULL,
    type_offre VARCHAR(20) NOT NULL,
    statut VARCHAR(20) NOT NULL,
    cv_path VARCHAR(255) NOT NULL,
    cv_nom VARCHAR(150) NOT NULL,
    lettre_path VARCHAR(255) NOT NULL,
    lettre_nom VARCHAR(150) NOT NULL,
    message VARCHAR(2000),
    motif_refus VARCHAR(500),
    accepted_at DATETIME(6),
    confirmation_deadline DATETIME(6),
    confirmed_at DATETIME(6),
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    confirmed_slot TINYINT GENERATED ALWAYS AS (CASE WHEN statut = 'CONFIRMEE' THEN 1 ELSE NULL END) STORED,
    UNIQUE KEY uk_candidature_etudiant_offre (etudiant_id, offre_id),
    UNIQUE KEY uk_candidature_confirmation (etudiant_id, annee_universitaire_id, type_offre, confirmed_slot),
    KEY idx_candidature_etudiant_etat (etudiant_id, statut),
    KEY idx_candidature_offre_etat (offre_id, statut, confirmation_deadline),
    KEY idx_candidature_expiration (statut, confirmation_deadline, id),
    CONSTRAINT fk_candidature_etudiant FOREIGN KEY (etudiant_id) REFERENCES etudiant(id),
    CONSTRAINT fk_candidature_inscription FOREIGN KEY (inscription_id) REFERENCES inscription_universitaire(id),
    CONSTRAINT fk_candidature_offre FOREIGN KEY (offre_id, annee_universitaire_id, type_offre)
        REFERENCES offre(id, annee_universitaire_id, type_offre),
    CONSTRAINT chk_candidature_etat CHECK (statut IN
        ('SOUMISE','EN_EXAMEN','ENTRETIEN','ACCEPTEE','REFUSEE','RETIREE','CONFIRMEE','ANNULEE','EXPIREE')),
    CONSTRAINT chk_candidature_delai CHECK (
        statut NOT IN ('ACCEPTEE','CONFIRMEE','ANNULEE','EXPIREE') OR
        (accepted_at IS NOT NULL AND confirmation_deadline IS NOT NULL AND accepted_at < confirmation_deadline)),
    CONSTRAINT chk_candidature_confirmee CHECK (statut <> 'CONFIRMEE' OR confirmed_at IS NOT NULL)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS entretien (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    candidature_id BIGINT UNSIGNED NOT NULL UNIQUE,
    date_heure DATETIME(6) NOT NULL,
    modalite VARCHAR(20) NOT NULL,
    lieu_ou_lien VARCHAR(255) NOT NULL,
    CONSTRAINT fk_entretien_candidature FOREIGN KEY (candidature_id) REFERENCES candidature(id),
    CONSTRAINT chk_entretien_modalite CHECK (modalite IN ('PRESENTIEL','VISIO'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS convention (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    candidature_id BIGINT UNSIGNED NOT NULL UNIQUE,
    date_debut DATE NOT NULL,
    date_fin DATE NOT NULL,
    statut VARCHAR(20) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT fk_convention_candidature FOREIGN KEY (candidature_id) REFERENCES candidature(id),
    CONSTRAINT chk_convention_dates CHECK (date_debut < date_fin),
    CONSTRAINT chk_convention_statut CHECK (statut IN ('BROUILLON','A_VALIDER','VALIDEE','SIGNEE','REFUSEE','ANNULEE'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT IGNORE INTO parametre_config (cle, valeur_numerique, unite, description, updated_at)
VALUES ('LETTRE_MOTIVATION_MAX_MO', 5, 'Mo', 'Taille maximale du PDF de motivation', UTC_TIMESTAMP(6));
