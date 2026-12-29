CREATE TABLE administration_nomination (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
    filiere_id BIGINT UNSIGNED NULL,
    compte_id BIGINT UNSIGNED NULL,
    action VARCHAR(32) NOT NULL,
    operateur VARCHAR(120) NOT NULL,
    motif VARCHAR(500) NOT NULL,
    date_action DATETIME(6) NOT NULL,
    CONSTRAINT fk_admin_filiere FOREIGN KEY (filiere_id) REFERENCES filiere(id),
    CONSTRAINT fk_admin_compte FOREIGN KEY (compte_id) REFERENCES compte(id)
);
CREATE TABLE administration_verrou (
    id INT NOT NULL PRIMARY KEY
);
INSERT INTO administration_verrou(id) VALUES (1);
