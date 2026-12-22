ALTER TABLE convention
    ADD COLUMN seuil_assez_bien DECIMAL(5,2) NULL,
    ADD COLUMN seuil_bien DECIMAL(5,2) NULL,
    ADD COLUMN seuil_tres_bien DECIMAL(5,2) NULL;

INSERT INTO parametre_config(cle,valeur_numerique,unite,description,updated_at) VALUES
('NOTE_SEUIL_ASSEZ_BIEN',12,'points','Seuil de la mention Assez bien (RG42)',UTC_TIMESTAMP(6)),
('NOTE_SEUIL_BIEN',14,'points','Seuil de la mention Bien (RG42)',UTC_TIMESTAMP(6)),
('NOTE_SEUIL_TRES_BIEN',16,'points','Seuil de la mention Très bien (RG42)',UTC_TIMESTAMP(6));
