WITH
types AS (
    SELECT 'ALL' AS kind UNION ALL SELECT 'PFE' UNION ALL SELECT 'STAGE_ETE' UNION ALL SELECT 'STAGE_INITIATION'
),
filters AS (
    SELECT f.id AS track, f.code, y.id AS year_id, y.cloturee, t.kind,
           UTC_TIMESTAMP() AS moment, CURRENT_DATE() AS local_day
    FROM filiere f CROSS JOIN annee_universitaire y CROSS JOIN types t
    WHERE f.code IN ('IID','GI')
),
students AS (
    SELECT i.id, i.etudiant_id, i.filiere_id, i.annee_universitaire_id, e.statut_validation
    FROM inscription_universitaire i JOIN etudiant e ON e.id=i.etudiant_id
),
applications AS (
    SELECT a.id,a.type_offre,a.statut,a.confirmation_deadline,
           s.etudiant_id,s.filiere_id,s.annee_universitaire_id,t.statut AS interview,t.date_heure
    FROM candidature a JOIN students s ON s.id=a.inscription_id
    LEFT JOIN entretien t ON t.candidature_id=a.id
),
documents AS (
    SELECT c.id,c.statut,c.date_debut,c.date_fin,c.encadrant_id,c.periodicite_rapports,c.delai_rapports,
           a.type_offre,a.etudiant_id,a.filiere_id,a.annee_universitaire_id
    FROM convention c JOIN applications a ON a.id=c.candidature_id
),
publications AS (
    SELECT o.annee_universitaire_id,p.filiere_id,o.type_offre,o.date_limite,
           o.statut AS offer_status,p.statut AS decision,o.ville,e.secteur
    FROM offre_publication_filiere p JOIN offre o ON o.id=p.offre_id
    JOIN entreprise e ON e.id=o.entreprise_id WHERE p.revision=o.revision_soumission
),
approvals AS (
    SELECT e.filiere_id,e.statut
    FROM entreprise_filiere e JOIN entreprise company ON company.id=e.entreprise_id
    JOIN compte c ON c.id=company.compte_id WHERE c.actif
),
minutes AS (
    SELECT p.soutenance_id,p.admis,
           ROW_NUMBER() OVER (PARTITION BY p.soutenance_id ORDER BY p.version DESC) AS rank_in_defense
    FROM proces_verbal p
),
amendments AS (
    SELECT v.convention_id,v.date_debut,v.date_fin,
           ROW_NUMBER() OVER (PARTITION BY v.convention_id ORDER BY v.decided_at DESC,v.id DESC) AS rank_in_convention
    FROM avenant_convention v WHERE v.statut='APPROUVEE'
),
periods AS (
    SELECT d.*, COALESCE(a.date_fin,d.date_fin) AS effective_end,
           COALESCE(a.date_debut,d.date_debut) AS effective_start
    FROM documents d LEFT JOIN amendments a ON a.convention_id=d.id AND a.rank_in_convention=1
    WHERE d.statut='SIGNEE'
),
deadlines AS (
    SELECT p.id,p.filiere_id,p.annee_universitaire_id,p.type_offre,p.effective_end,p.delai_rapports,
           DATE_ADD(GREATEST(p.effective_start,COALESCE(MAX(DATE(r.depose_le)),p.effective_start)),
                    INTERVAL p.periodicite_rapports DAY) AS due
    FROM periods p LEFT JOIN rapport_avancement r ON r.convention_id=p.id
    GROUP BY p.id,p.filiere_id,p.annee_universitaire_id,p.type_offre,p.effective_end,p.delai_rapports,
             p.effective_start,p.periodicite_rapports
),
students_by_scope AS (
    SELECT f.code,f.year_id,f.kind,COUNT(DISTINCT s.etudiant_id) AS cohort,
           COUNT(DISTINCT IF(s.statut_validation='EN_ATTENTE',s.etudiant_id,NULL)) AS pending
    FROM filters f LEFT JOIN students s ON s.filiere_id=f.track AND s.annee_universitaire_id=f.year_id
    GROUP BY f.code,f.year_id,f.kind
),
scope_documents AS (
    SELECT f.code,f.year_id,f.kind,f.cloturee,f.local_day,d.*
    FROM filters f JOIN documents d ON d.filiere_id=f.track AND d.annee_universitaire_id=f.year_id
        AND (f.kind='ALL' OR f.kind=d.type_offre)
),
scope_applications AS (
    SELECT f.code,f.year_id,f.kind,f.moment,a.*
    FROM filters f JOIN applications a ON a.filiere_id=f.track AND a.annee_universitaire_id=f.year_id
        AND (f.kind='ALL' OR f.kind=a.type_offre)
),
scope_publications AS (
    SELECT f.code,f.year_id,f.kind,f.cloturee,f.local_day,p.*
    FROM filters f JOIN publications p ON p.filiere_id=f.track AND p.annee_universitaire_id=f.year_id
        AND (f.kind='ALL' OR f.kind=p.type_offre)
),
approved_publications AS (
    SELECT * FROM scope_publications WHERE decision='VALIDEE' AND offer_status IN ('PUBLIEE','CLOTUREE')
),
scope_defenses AS (
    SELECT d.code,d.year_id,d.kind,
           CASE WHEN m.admis=1 THEN 'Admis' WHEN m.admis=0 THEN 'Non admis'
                WHEN s.date_heure_debut>UTC_TIMESTAMP() THEN 'Programmées' ELSE 'En attente du résultat' END AS category
    FROM scope_documents d JOIN soutenance s ON s.convention_id=d.id
    LEFT JOIN minutes m ON m.soutenance_id=s.id AND m.rank_in_defense=1
),
counts AS (
    SELECT f.code,f.year_id,f.kind,
        (SELECT COUNT(DISTINCT d.etudiant_id) FROM scope_documents d
         WHERE (d.code,d.year_id,d.kind)=(f.code,f.year_id,f.kind) AND d.statut='SIGNEE') AS placed,
        (SELECT COUNT(*) FROM scope_documents d
         WHERE (d.code,d.year_id,d.kind)=(f.code,f.year_id,f.kind) AND d.statut='A_VALIDER') AS conventions_pending,
        (SELECT COUNT(*) FROM scope_documents d
         WHERE (d.code,d.year_id,d.kind)=(f.code,f.year_id,f.kind) AND d.statut='VALIDEE'
           AND d.date_debut>f.local_day AND NOT f.cloturee) AS signatures_pending,
        (SELECT COUNT(*) FROM approved_publications p
         WHERE (p.code,p.year_id,p.kind)=(f.code,f.year_id,f.kind)) AS offers,
        (SELECT COUNT(*) FROM approved_publications p
         WHERE (p.code,p.year_id,p.kind)=(f.code,f.year_id,f.kind) AND p.offer_status='PUBLIEE'
           AND p.date_limite>=f.local_day AND NOT f.cloturee) AS offers_active,
        (SELECT COUNT(*) FROM scope_publications p
         WHERE (p.code,p.year_id,p.kind)=(f.code,f.year_id,f.kind) AND p.decision='EN_ATTENTE'
           AND p.offer_status IN ('EN_ATTENTE','PUBLIEE') AND NOT f.cloturee) AS offers_pending,
        (SELECT COUNT(*) FROM approvals a WHERE a.filiere_id=f.track AND a.statut='VALIDEE') AS companies,
        (SELECT COUNT(*) FROM approvals a WHERE a.filiere_id=f.track AND a.statut='EN_ATTENTE') AS companies_pending,
        (SELECT COUNT(*) FROM scope_applications a WHERE (a.code,a.year_id,a.kind)=(f.code,f.year_id,f.kind)
           AND (a.statut IN ('SOUMISE','EN_EXAMEN','ENTRETIEN') OR
                (a.statut='ACCEPTEE' AND a.confirmation_deadline>f.moment))) AS applications_active,
        (SELECT COUNT(*) FROM scope_applications a WHERE (a.code,a.year_id,a.kind)=(f.code,f.year_id,f.kind)
           AND a.statut='ENTRETIEN' AND a.interview='PLANIFIE' AND a.date_heure>f.moment) AS interviews,
        (SELECT COUNT(*) FROM deadlines d WHERE d.filiere_id=f.track AND d.annee_universitaire_id=f.year_id
           AND (f.kind='ALL' OR f.kind=d.type_offre) AND NOT f.cloturee
           AND d.due<=d.effective_end AND d.due<f.local_day
           AND f.local_day<=DATE_ADD(d.effective_end,INTERVAL d.delai_rapports DAY)) AS late,
        (SELECT COUNT(*) FROM scope_defenses d WHERE (d.code,d.year_id,d.kind)=(f.code,f.year_id,f.kind)
           AND d.category='Programmées') AS defenses_planned
    FROM filters f
),
charts AS (
    SELECT code,year_id,kind,'secteurs' AS metric,secteur AS label,COUNT(*) AS amount
    FROM approved_publications GROUP BY code,year_id,kind,secteur
    UNION ALL SELECT code,year_id,kind,'villes',ville,COUNT(*) FROM approved_publications GROUP BY code,year_id,kind,ville
    UNION ALL SELECT code,year_id,kind,'candidaturesParStatut',statut,COUNT(*)
    FROM scope_applications GROUP BY code,year_id,kind,statut
    UNION ALL SELECT code,year_id,kind,'conventionsParStatut',statut,COUNT(*)
    FROM scope_documents GROUP BY code,year_id,kind,statut
    UNION ALL SELECT code,year_id,kind,'resultatsSoutenances',category,COUNT(*)
    FROM scope_defenses GROUP BY code,year_id,kind,category
    UNION ALL SELECT d.code,d.year_id,d.kind,'encadrants',CONCAT(c.prenom,' ',c.nom),COUNT(DISTINCT d.etudiant_id)
    FROM scope_documents d JOIN enseignant e ON e.id=d.encadrant_id JOIN compte c ON c.id=e.compte_id
    WHERE d.statut IN ('VALIDEE','SIGNEE') GROUP BY d.code,d.year_id,d.kind,c.id,c.prenom,c.nom
)
SELECT c.code,c.year_id,c.kind,JSON_OBJECT(
    'etudiants',s.cohort,'places',c.placed,'sansStage',s.cohort-c.placed,'etudiantsEnAttente',s.pending,
    'tauxPlacement',IF(s.cohort=0,0,ROUND(100.00*c.placed/s.cohort,2)),
    'conventionsEnAttente',c.conventions_pending,'signaturesEnAttente',c.signatures_pending,
    'offres',c.offers,'offresActives',c.offers_active,'offresAValider',c.offers_pending,
    'entreprisesAutorisees',c.companies,'demandesEntrepriseEnAttente',c.companies_pending,
    'candidaturesActives',c.applications_active,'entretiensProgrammes',c.interviews,
    'rapportsEnRetard',c.late,'soutenancesProgrammees',c.defenses_planned,
    'chargeEncadrement',COALESCE((SELECT SUM(a.amount) FROM charts a
       WHERE (a.code,a.year_id,a.kind)=(c.code,c.year_id,c.kind) AND a.metric='encadrants'),0)),
    COALESCE((SELECT JSON_ARRAYAGG(JSON_ARRAY(a.metric,a.label,a.amount)) FROM charts a
       WHERE (a.code,a.year_id,a.kind)=(c.code,c.year_id,c.kind)),JSON_ARRAY())
FROM counts c JOIN students_by_scope s USING (code,year_id,kind) ORDER BY c.code,c.year_id,c.kind;
