-- Données de référence initiales StageENSA (idempotent)

INSERT IGNORE INTO filiere (code, libelle, actif) VALUES
('IID', 'Informatique et Ingénierie des Données', TRUE),
('GI', 'Génie Informatique', TRUE),
('GE', 'Génie Électrique', TRUE),
('GP', 'Génie des Procédés', TRUE),
('IRIC', 'Ingénierie des Réseaux Intelligents et Cybersécurité', TRUE);

INSERT IGNORE INTO annee_universitaire (libelle, date_debut, date_fin, active, cloturee) VALUES
('2026-2027', '2026-09-01', '2027-07-31', TRUE, FALSE);

INSERT IGNORE INTO competence (libelle) VALUES
('Java'), ('Spring Boot'), ('React'), ('TypeScript'), ('SQL / MySQL'),
('Python'), ('Docker'), ('Git'), ('Linux'), ('Analyse de données');

INSERT IGNORE INTO parametre_config (cle, valeur_numerique, unite, description, updated_at) VALUES
('CANDIDATURES_ACTIVES_MAX', 5.00, 'nombre', 'Nombre maximum de candidatures actives simultanées par étudiant (RG17)', UTC_TIMESTAMP(6)),
('CONFIRMATION_DELAI_JOURS', 7.00, 'jours', 'Délai de confirmation d''une acceptation en jours (RG22)', UTC_TIMESTAMP(6)),
('ENCADREMENT_MAX_PAR_ENSEIGNANT', 8.00, 'etudiants', 'Nombre maximum d''étudiants encadrés par enseignant et année (RG32)', UTC_TIMESTAMP(6)),
('CONVENTION_ALERTE_JOURS', 7.00, 'jours', 'Délai d''alerte avant début de stage si convention non signée (RG28)', UTC_TIMESTAMP(6)),
('RAPPORT_AVANCEMENT_FREQUENCE_JOURS', 15.00, 'jours', 'Fréquence maximale entre deux rapports d''avancement (RG33)', UTC_TIMESTAMP(6)),
('RAPPORT_FINAL_TAILLE_MAX_MO', 20.00, 'Mo', 'Taille maximale du rapport final PDF en Mo (RG38)', UTC_TIMESTAMP(6)),
('CV_TAILLE_MAX_MO', 5.00, 'Mo', 'Taille maximale du CV PDF étudiant en Mo (F1.5)', UTC_TIMESTAMP(6)),
('SOUTENANCE_DUREE_MINUTES', 45.00, 'minutes', 'Durée d''un créneau de soutenance en minutes (RG40)', UTC_TIMESTAMP(6)),
('NOTE_POIDS_JURY', 0.60, 'ratio', 'Pondération de la moyenne du jury dans la note finale PFE (RG41)', UTC_TIMESTAMP(6)),
('NOTE_POIDS_TUTEUR', 0.40, 'ratio', 'Pondération de l''évaluation tuteur dans la note finale PFE (RG41)', UTC_TIMESTAMP(6)),
('NOTE_SEUIL_ADMISSION', 10.00, 'points', 'Note minimale d''admission sur 20 (RG42)', UTC_TIMESTAMP(6));
