-- StageENSA — Schéma SQL Phase 2 (Module 1 + socle transversal)
-- Moteur InnoDB, UTF8MB4. À exécuter sur stageensa_dev (ou stageensa_test).

CREATE TABLE IF NOT EXISTS filiere (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    code VARCHAR(20) NOT NULL,
    libelle VARCHAR(120) NOT NULL,
    actif BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (id),
    UNIQUE KEY uk_filiere_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS annee_universitaire (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    libelle VARCHAR(20) NOT NULL,
    date_debut DATE NOT NULL,
    date_fin DATE NOT NULL,
    active BOOLEAN NOT NULL DEFAULT FALSE,
    cloturee BOOLEAN NOT NULL DEFAULT FALSE,
    cloturee_at DATETIME(6) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_annee_libelle (libelle),
    CONSTRAINT chk_annee_dates CHECK (date_debut < date_fin)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS compte (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    email VARCHAR(190) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    role VARCHAR(20) NOT NULL,
    nom VARCHAR(80) NOT NULL,
    prenom VARCHAR(80) NOT NULL,
    telephone VARCHAR(30) NULL,
    actif BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_compte_email (email),
    CONSTRAINT chk_compte_role CHECK (role IN ('ETUDIANT', 'ENTREPRISE', 'ENSEIGNANT', 'COORDINATEUR'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS etudiant (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    compte_id BIGINT UNSIGNED NOT NULL,
    numero_etudiant VARCHAR(40) NOT NULL,
    cv_path VARCHAR(255) NULL,
    cv_original_name VARCHAR(255) NULL,
    liens_pro VARCHAR(500) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_etudiant_compte (compte_id),
    UNIQUE KEY uk_etudiant_numero (numero_etudiant),
    CONSTRAINT fk_etudiant_compte FOREIGN KEY (compte_id) REFERENCES compte (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS inscription_universitaire (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    etudiant_id BIGINT UNSIGNED NOT NULL,
    filiere_id BIGINT UNSIGNED NOT NULL,
    annee_universitaire_id BIGINT UNSIGNED NOT NULL,
    annee_etude INT NOT NULL,
    est_derniere_annee BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_inscription_etudiant_annee (etudiant_id, annee_universitaire_id),
    KEY idx_inscription_filiere_annee (filiere_id, annee_universitaire_id),
    CONSTRAINT fk_inscription_etudiant FOREIGN KEY (etudiant_id) REFERENCES etudiant (id),
    CONSTRAINT fk_inscription_filiere FOREIGN KEY (filiere_id) REFERENCES filiere (id),
    CONSTRAINT fk_inscription_annee FOREIGN KEY (annee_universitaire_id) REFERENCES annee_universitaire (id),
    CONSTRAINT chk_inscription_annee_etude CHECK (annee_etude BETWEEN 1 AND 5)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS competence (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    libelle VARCHAR(80) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_competence_libelle (libelle)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS etudiant_competence (
    etudiant_id BIGINT UNSIGNED NOT NULL,
    competence_id BIGINT UNSIGNED NOT NULL,
    PRIMARY KEY (etudiant_id, competence_id),
    CONSTRAINT fk_ec_etudiant FOREIGN KEY (etudiant_id) REFERENCES etudiant (id) ON DELETE CASCADE,
    CONSTRAINT fk_ec_competence FOREIGN KEY (competence_id) REFERENCES competence (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS entreprise (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    compte_id BIGINT UNSIGNED NOT NULL,
    raison_sociale VARCHAR(150) NOT NULL,
    secteur VARCHAR(100) NOT NULL,
    ville VARCHAR(80) NOT NULL,
    responsable_nom VARCHAR(120) NOT NULL,
    statut_validation VARCHAR(20) NOT NULL,
    motif_refus VARCHAR(500) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_entreprise_compte (compte_id),
    KEY idx_entreprise_statut_ville (statut_validation, secteur, ville),
    CONSTRAINT fk_entreprise_compte FOREIGN KEY (compte_id) REFERENCES compte (id),
    CONSTRAINT chk_entreprise_statut CHECK (statut_validation IN ('EN_ATTENTE', 'VALIDEE', 'REFUSEE'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS enseignant (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    compte_id BIGINT UNSIGNED NOT NULL,
    specialite VARCHAR(120) NULL,
    departement VARCHAR(120) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_enseignant_compte (compte_id),
    CONSTRAINT fk_enseignant_compte FOREIGN KEY (compte_id) REFERENCES compte (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS coordinateur (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    compte_id BIGINT UNSIGNED NOT NULL,
    filiere_id BIGINT UNSIGNED NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_coordinateur_compte (compte_id),
    CONSTRAINT fk_coordinateur_compte FOREIGN KEY (compte_id) REFERENCES compte (id),
    CONSTRAINT fk_coordinateur_filiere FOREIGN KEY (filiere_id) REFERENCES filiere (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS parametre_config (
    cle VARCHAR(60) NOT NULL,
    valeur_numerique DECIMAL(10,2) NOT NULL,
    unite VARCHAR(30) NOT NULL,
    description VARCHAR(255) NOT NULL,
    updated_by BIGINT UNSIGNED NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (cle),
    CONSTRAINT fk_param_updated_by FOREIGN KEY (updated_by) REFERENCES compte (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS historique_validation (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    entite_type VARCHAR(40) NOT NULL,
    entite_id BIGINT UNSIGNED NOT NULL,
    decision VARCHAR(80) NOT NULL,
    motif VARCHAR(500) NULL,
    auteur_compte_id BIGINT UNSIGNED NOT NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_hist_entite (entite_type, entite_id, created_at),
    CONSTRAINT fk_hist_auteur FOREIGN KEY (auteur_compte_id) REFERENCES compte (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS notification (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    destinataire_compte_id BIGINT UNSIGNED NOT NULL,
    type_evenement VARCHAR(50) NOT NULL,
    titre VARCHAR(180) NOT NULL,
    message TEXT NOT NULL,
    lu BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_notif_dest_lu (destinataire_compte_id, lu, created_at),
    CONSTRAINT fk_notif_dest FOREIGN KEY (destinataire_compte_id) REFERENCES compte (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS notification_outbox (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    dedup_key VARCHAR(120) NULL,
    destinataire_email VARCHAR(190) NOT NULL,
    sujet VARCHAR(200) NOT NULL,
    corps TEXT NOT NULL,
    statut VARCHAR(20) NOT NULL,
    tentatives INT UNSIGNED NOT NULL DEFAULT 0,
    last_error VARCHAR(500) NULL,
    created_at DATETIME(6) NOT NULL,
    sent_at DATETIME(6) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_outbox_dedup (dedup_key),
    KEY idx_outbox_statut (statut, created_at),
    CONSTRAINT chk_outbox_statut CHECK (statut IN ('EN_ATTENTE', 'ENVOYEE', 'ECHEC'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
