ALTER TABLE entretien
    ADD COLUMN statut VARCHAR(12) NULL,
    ADD COLUMN revision INT NOT NULL DEFAULT 0,
    ADD COLUMN action_le DATETIME(6) NULL,
    ADD CONSTRAINT chk_entretien_statut CHECK (statut IN ('PLANIFIE','REALISE','ANNULE','ABSENT'));

-- Aucun constat de présence n'est attribué aux dossiers historiques.
UPDATE entretien e JOIN candidature c ON c.id=e.candidature_id
SET e.statut='PLANIFIE' WHERE c.statut='ENTRETIEN';

CREATE TABLE entretien_historique (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    entretien_id BIGINT UNSIGNED NOT NULL,
    revision INT NOT NULL,
    action VARCHAR(20) NOT NULL,
    statut VARCHAR(12) NOT NULL,
    date_heure DATETIME(6) NOT NULL,
    modalite VARCHAR(20) NOT NULL,
    lieu_ou_lien VARCHAR(255) NOT NULL,
    auteur_id BIGINT UNSIGNED NOT NULL,
    action_le DATETIME(6) NOT NULL,
    UNIQUE KEY uk_entretien_historique_revision (entretien_id, revision),
    CONSTRAINT fk_entretien_historique_entretien FOREIGN KEY (entretien_id) REFERENCES entretien(id),
    CONSTRAINT fk_entretien_historique_auteur FOREIGN KEY (auteur_id) REFERENCES compte(id)
);
