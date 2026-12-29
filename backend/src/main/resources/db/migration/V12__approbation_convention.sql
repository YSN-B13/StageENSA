CREATE TABLE convention_version (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    convention_id BIGINT UNSIGNED NOT NULL,
    version_document INT NOT NULL,
    empreinte CHAR(64) NOT NULL,
    pdf_original LONGBLOB NOT NULL,
    pdf_final LONGBLOB NULL,
    UNIQUE KEY uk_convention_version (convention_id, version_document),
    CONSTRAINT fk_version_convention FOREIGN KEY (convention_id) REFERENCES convention(id)
);

CREATE TABLE convention_approbation (
    id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    version_id BIGINT UNSIGNED NOT NULL,
    signataire_id BIGINT UNSIGNED NOT NULL,
    identite VARCHAR(250) NOT NULL,
    role VARCHAR(20) NOT NULL,
    consentement BOOLEAN NOT NULL,
    signee_le DATETIME(6) NOT NULL,
    UNIQUE KEY uk_approbation_role (version_id, role),
    CONSTRAINT fk_approbation_version FOREIGN KEY (version_id) REFERENCES convention_version(id),
    CONSTRAINT fk_approbation_signataire FOREIGN KEY (signataire_id) REFERENCES compte(id),
    CONSTRAINT chk_approbation_role CHECK (role IN ('ETUDIANT','ENTREPRISE','COORDINATEUR')),
    CONSTRAINT chk_approbation_consentement CHECK (consentement = TRUE)
);

INSERT INTO convention_version(convention_id, version_document, empreinte, pdf_original)
SELECT id, 1, LOWER(SHA2(pdf_valide, 256)), pdf_valide
FROM convention WHERE pdf_valide IS NOT NULL;

ALTER TABLE convention_document_signe ADD COLUMN version_pdf_valide INT NOT NULL DEFAULT 1;
