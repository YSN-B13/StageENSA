-- Phase 4. À appliquer une fois, après schema-v3.sql, sur la base StageENSA sélectionnée.
CREATE TABLE tuteur (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    entreprise_id BIGINT UNSIGNED NOT NULL,
    nom VARCHAR(80) NOT NULL,
    prenom VARCHAR(80) NOT NULL,
    email VARCHAR(190) NOT NULL,
    fonction VARCHAR(100) NOT NULL,
    UNIQUE KEY uk_tuteur_entreprise_email (entreprise_id,email),
    CONSTRAINT fk_tuteur_entreprise FOREIGN KEY (entreprise_id) REFERENCES entreprise(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

ALTER TABLE convention
    ADD COLUMN numero VARCHAR(30) NULL,
    ADD COLUMN tuteur_id BIGINT UNSIGNED NULL,
    ADD COLUMN encadrant_id BIGINT UNSIGNED NULL,
    ADD COLUMN sujet VARCHAR(255) NULL,
    ADD COLUMN missions TEXT NULL,
    ADD COLUMN gratification_prevue BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN montant_mensuel DECIMAL(10,2) NULL,
    ADD COLUMN motif_decision VARCHAR(500) NULL,
    ADD COLUMN pdf_valide LONGBLOB NULL,
    ADD COLUMN validee_le DATETIME(6) NULL,
    ADD COLUMN signee_le DATETIME(6) NULL,
    ADD COLUMN periodicite_rapports INT NULL,
    ADD COLUMN delai_rapports INT NULL,
    ADD COLUMN seuil_admission DECIMAL(5,2) NULL,
    ADD UNIQUE KEY uk_convention_numero (numero),
    ADD KEY idx_convention_charge (encadrant_id,statut),
    ADD KEY idx_convention_alerte (statut,date_debut,id),
    ADD CONSTRAINT fk_convention_tuteur FOREIGN KEY (tuteur_id) REFERENCES tuteur(id),
    ADD CONSTRAINT fk_convention_encadrant FOREIGN KEY (encadrant_id) REFERENCES enseignant(id),
    ADD CONSTRAINT chk_convention_gratification CHECK (
        (gratification_prevue = FALSE AND montant_mensuel IS NULL) OR
        (gratification_prevue = TRUE AND montant_mensuel IS NOT NULL AND montant_mensuel > 0));

CREATE TABLE sequence_convention (
    annee INT NOT NULL PRIMARY KEY,
    dernier INT NOT NULL CHECK (dernier BETWEEN 1 AND 9999)
) ENGINE=InnoDB;

CREATE TABLE convention_document_signe (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    convention_id BIGINT UNSIGNED NOT NULL,
    version INT NOT NULL,
    chemin VARCHAR(255) NOT NULL,
    nom_fichier VARCHAR(150) NOT NULL,
    auteur_id BIGINT UNSIGNED NOT NULL,
    depose_le DATETIME(6) NOT NULL,
    UNIQUE KEY uk_document_signe_version (convention_id,version),
    CONSTRAINT fk_document_signe_convention FOREIGN KEY (convention_id) REFERENCES convention(id),
    CONSTRAINT fk_document_signe_auteur FOREIGN KEY (auteur_id) REFERENCES compte(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE avenant_convention (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    convention_id BIGINT UNSIGNED NOT NULL,
    numero_avenant INT NOT NULL,
    auteur_id BIGINT UNSIGNED NOT NULL,
    objet VARCHAR(180) NOT NULL,
    motif VARCHAR(500) NOT NULL,
    sujet VARCHAR(255) NOT NULL,
    missions TEXT NOT NULL,
    date_debut DATE NOT NULL,
    date_fin DATE NOT NULL,
    gratification_prevue BOOLEAN NOT NULL,
    montant_mensuel DECIMAL(10,2),
    statut VARCHAR(20) NOT NULL CHECK (statut IN ('BROUILLON','A_VALIDER','APPROUVEE','REFUSEE')),
    motif_refus VARCHAR(500),
    decided_at DATETIME(6),
    created_at DATETIME(6) NOT NULL,
    UNIQUE KEY uk_avenant_numero (convention_id,numero_avenant),
    KEY idx_avenant_effet (convention_id,statut,decided_at,id),
    CONSTRAINT fk_avenant_convention FOREIGN KEY (convention_id) REFERENCES convention(id),
    CONSTRAINT fk_avenant_auteur FOREIGN KEY (auteur_id) REFERENCES compte(id),
    CONSTRAINT chk_avenant_dates CHECK (date_debut < date_fin),
    CONSTRAINT chk_avenant_gratification CHECK (
        (gratification_prevue = FALSE AND montant_mensuel IS NULL) OR
        (gratification_prevue = TRUE AND montant_mensuel IS NOT NULL AND montant_mensuel > 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE rapport_avancement (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    convention_id BIGINT UNSIGNED NOT NULL,
    titre VARCHAR(180) NOT NULL,
    resume VARCHAR(2500),
    chemin VARCHAR(255) NOT NULL,
    nom_fichier VARCHAR(150) NOT NULL,
    depose_le DATETIME(6) NOT NULL,
    KEY idx_rapport_convention_date (convention_id,depose_le,id),
    CONSTRAINT fk_rapport_convention FOREIGN KEY (convention_id) REFERENCES convention(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE commentaire_rapport (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    rapport_id BIGINT UNSIGNED NOT NULL,
    auteur_id BIGINT UNSIGNED NOT NULL,
    role VARCHAR(20) NOT NULL CHECK (role IN ('ENTREPRISE','ENSEIGNANT')),
    tuteur_id BIGINT UNSIGNED NULL,
    contenu VARCHAR(3000) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    KEY idx_commentaire_rapport (rapport_id,created_at),
    CONSTRAINT fk_commentaire_rapport FOREIGN KEY (rapport_id) REFERENCES rapport_avancement(id),
    CONSTRAINT fk_commentaire_compte FOREIGN KEY (auteur_id) REFERENCES compte(id),
    CONSTRAINT fk_commentaire_tuteur FOREIGN KEY (tuteur_id) REFERENCES tuteur(id),
    CONSTRAINT chk_commentaire_tuteur CHECK (
        (role = 'ENTREPRISE' AND tuteur_id IS NOT NULL) OR (role = 'ENSEIGNANT' AND tuteur_id IS NULL))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE critere_evaluation (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    libelle VARCHAR(120) NOT NULL UNIQUE,
    actif BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE evaluation_tuteur (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    convention_id BIGINT UNSIGNED NOT NULL UNIQUE,
    auteur_id BIGINT UNSIGNED NOT NULL,
    tuteur_id BIGINT UNSIGNED NOT NULL,
    appreciation VARCHAR(3000) NOT NULL,
    moyenne DECIMAL(4,2) NOT NULL CHECK (moyenne BETWEEN 0 AND 20),
    note_finale DECIMAL(4,2),
    admis BOOLEAN,
    mention VARCHAR(30),
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT fk_evaluation_convention FOREIGN KEY (convention_id) REFERENCES convention(id),
    CONSTRAINT fk_evaluation_auteur FOREIGN KEY (auteur_id) REFERENCES compte(id),
    CONSTRAINT fk_evaluation_tuteur FOREIGN KEY (tuteur_id) REFERENCES tuteur(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE note_critere_tuteur (
    evaluation_id BIGINT UNSIGNED NOT NULL,
    critere_id BIGINT UNSIGNED NOT NULL,
    libelle VARCHAR(120) NOT NULL,
    note DECIMAL(4,2) NOT NULL CHECK (note BETWEEN 0 AND 20),
    PRIMARY KEY (evaluation_id,critere_id),
    CONSTRAINT fk_note_evaluation FOREIGN KEY (evaluation_id) REFERENCES evaluation_tuteur(id),
    CONSTRAINT fk_note_critere FOREIGN KEY (critere_id) REFERENCES critere_evaluation(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO critere_evaluation(libelle) VALUES
('Compétences techniques'),('Qualité du travail'),('Autonomie'),('Communication'),('Professionnalisme');

INSERT IGNORE INTO parametre_config(cle,valeur_numerique,unite,description,updated_at) VALUES
('RAPPORT_AVANCEMENT_DEPOT_APRES_FIN_JOURS',15,'jours','Délai de dépôt après fin du stage (RG34)',UTC_TIMESTAMP(6)),
('RAPPORT_AVANCEMENT_TAILLE_MAX_MO',10,'Mo','Taille du rapport périodique',UTC_TIMESTAMP(6)),
('CONVENTION_SIGNEE_TAILLE_MAX_MO',10,'Mo','Taille de la convention signée',UTC_TIMESTAMP(6));
