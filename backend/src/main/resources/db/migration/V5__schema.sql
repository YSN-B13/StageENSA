-- Phase 5. Appliquer après schema-v4.sql sur une base StageENSA identifiée.
CREATE TABLE salle (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(30) NOT NULL UNIQUE,
    batiment VARCHAR(60) NOT NULL,
    capacite INT UNSIGNED NOT NULL CHECK (capacite > 0),
    disponible BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE rapport_final (
    convention_id BIGINT UNSIGNED PRIMARY KEY,
    auteur_id BIGINT UNSIGNED NOT NULL,
    chemin VARCHAR(255) NOT NULL,
    nom_fichier VARCHAR(150) NOT NULL,
    depose_le DATETIME(6) NOT NULL,
    CONSTRAINT fk_final_convention FOREIGN KEY (convention_id) REFERENCES convention(id),
    CONSTRAINT fk_final_auteur FOREIGN KEY (auteur_id) REFERENCES compte(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE soutenance (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    convention_id BIGINT UNSIGNED NOT NULL UNIQUE,
    salle_id BIGINT UNSIGNED NOT NULL,
    date_heure_debut DATETIME(6) NOT NULL,
    date_heure_fin DATETIME(6) NOT NULL,
    poids_jury DECIMAL(3,2) NOT NULL CHECK (poids_jury > 0 AND poids_jury < 1),
    seuil_admission DECIMAL(4,2) NOT NULL CHECK (seuil_admission BETWEEN 0 AND 20),
    CONSTRAINT chk_soutenance_creneau CHECK (date_heure_debut < date_heure_fin),
    CONSTRAINT fk_soutenance_rapport FOREIGN KEY (convention_id) REFERENCES rapport_final(convention_id),
    CONSTRAINT fk_soutenance_salle FOREIGN KEY (salle_id) REFERENCES salle(id),
    INDEX idx_soutenance_salle_creneau (salle_id, date_heure_debut, date_heure_fin),
    INDEX idx_soutenance_debut (date_heure_debut, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE membre_jury (
    soutenance_id BIGINT UNSIGNED NOT NULL,
    enseignant_id BIGINT UNSIGNED NOT NULL,
    role_jury VARCHAR(20) NOT NULL CHECK (role_jury IN ('ENCADRANT','PRESIDENT','RAPPORTEUR')),
    note DECIMAL(4,2) CHECK (note BETWEEN 0 AND 20),
    note_saisie_at DATETIME(6),
    PRIMARY KEY (soutenance_id, enseignant_id),
    UNIQUE KEY uk_jury_fonction (soutenance_id, role_jury),
    CONSTRAINT fk_jury_soutenance FOREIGN KEY (soutenance_id) REFERENCES soutenance(id),
    CONSTRAINT fk_jury_enseignant FOREIGN KEY (enseignant_id) REFERENCES enseignant(id),
    INDEX idx_jury_enseignant_soutenance (enseignant_id, soutenance_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE proces_verbal (
    soutenance_id BIGINT UNSIGNED NOT NULL,
    version INT UNSIGNED NOT NULL CHECK (version > 0),
    valide_par BIGINT UNSIGNED NOT NULL,
    valide_le DATETIME(6) NOT NULL,
    note_jury DECIMAL(4,2) NOT NULL CHECK (note_jury BETWEEN 0 AND 20),
    note_tuteur DECIMAL(4,2) NOT NULL CHECK (note_tuteur BETWEEN 0 AND 20),
    note_finale DECIMAL(4,2) NOT NULL CHECK (note_finale BETWEEN 0 AND 20),
    admis BOOLEAN NOT NULL,
    mention VARCHAR(30),
    pdf LONGBLOB NOT NULL,
    PRIMARY KEY (soutenance_id, version),
    CONSTRAINT fk_pv_soutenance FOREIGN KEY (soutenance_id) REFERENCES soutenance(id),
    CONSTRAINT fk_pv_coordinateur FOREIGN KEY (valide_par) REFERENCES compte(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE demande_correction_note (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    soutenance_id BIGINT UNSIGNED NOT NULL,
    enseignant_id BIGINT UNSIGNED NOT NULL,
    auteur_id BIGINT UNSIGNED NOT NULL,
    version_pv INT UNSIGNED NOT NULL,
    note_precedente DECIMAL(4,2) NOT NULL CHECK (note_precedente BETWEEN 0 AND 20),
    note_proposee DECIMAL(4,2) NOT NULL CHECK (note_proposee BETWEEN 0 AND 20),
    motif VARCHAR(500) NOT NULL,
    statut VARCHAR(20) NOT NULL DEFAULT 'A_TRAITER' CHECK (statut IN ('A_TRAITER','APPROUVEE','REFUSEE')),
    created_at DATETIME(6) NOT NULL,
    decide_par BIGINT UNSIGNED,
    decide_le DATETIME(6),
    motif_decision VARCHAR(500),
    CONSTRAINT fk_correction_jure FOREIGN KEY (soutenance_id, enseignant_id) REFERENCES membre_jury(soutenance_id, enseignant_id),
    CONSTRAINT fk_correction_pv FOREIGN KEY (soutenance_id, version_pv) REFERENCES proces_verbal(soutenance_id, version),
    CONSTRAINT fk_correction_auteur FOREIGN KEY (auteur_id) REFERENCES compte(id),
    CONSTRAINT fk_correction_decideur FOREIGN KEY (decide_par) REFERENCES compte(id),
    INDEX idx_correction_soutenance (soutenance_id, statut, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT IGNORE INTO parametre_config (cle, valeur_numerique, unite, description, updated_at) VALUES
('RAPPORT_FINAL_TAILLE_MAX_MO',20,'Mo','Limite du rapport final PDF',UTC_TIMESTAMP(6)),
('SOUTENANCE_DUREE_MINUTES',45,'minutes','Durée d’une soutenance',UTC_TIMESTAMP(6)),
('NOTE_POIDS_JURY',0.60,'ratio','Pondération du jury PFE',UTC_TIMESTAMP(6)),
('NOTE_POIDS_TUTEUR',0.40,'ratio','Pondération complémentaire du tuteur PFE',UTC_TIMESTAMP(6));
