WITH filters AS (
    SELECT 'ALL' AS type_stage UNION ALL SELECT 'PFE' UNION ALL SELECT 'STAGE_ETE' UNION ALL SELECT 'STAGE_INITIATION'
)
SELECT f.code, y.id, t.type_stage,
       (SELECT COUNT(DISTINCT i.etudiant_id) FROM inscription_universitaire i
        WHERE i.filiere_id=f.id AND i.annee_universitaire_id=y.id) AS inscrits,
       (SELECT COUNT(DISTINCT a.etudiant_id) FROM candidature a
        WHERE (t.type_stage='ALL' OR a.type_offre=t.type_stage)
          AND a.inscription_id IN (SELECT i.id FROM inscription_universitaire i
                         WHERE i.filiere_id=f.id AND i.annee_universitaire_id=y.id)
          AND a.id IN (SELECT c.candidature_id FROM convention c WHERE c.statut='SIGNEE')) AS places,
       (SELECT COUNT(DISTINCT p.offre_id) FROM offre_publication_filiere p
        WHERE p.filiere_id=f.id AND p.statut='VALIDEE' AND EXISTS (
            SELECT 1 FROM offre o WHERE o.id=p.offre_id AND o.revision_soumission=p.revision
            AND o.annee_universitaire_id=y.id AND o.statut IN ('PUBLIEE','CLOTUREE')
            AND (t.type_stage='ALL' OR o.type_offre=t.type_stage))) AS offres,
       (SELECT COUNT(*) FROM entreprise_filiere ef
        WHERE ef.filiere_id=f.id AND ef.statut='VALIDEE' AND EXISTS (
            SELECT 1 FROM entreprise e JOIN compte u ON u.id=e.compte_id
            WHERE e.id=ef.entreprise_id AND u.actif)) AS entreprises,
       (SELECT COUNT(s.id) FROM soutenance s WHERE s.convention_id IN (
            SELECT c.id FROM convention c WHERE c.candidature_id IN (
                SELECT a.id FROM candidature a
                WHERE (t.type_stage='ALL' OR a.type_offre=t.type_stage)
                AND a.inscription_id IN (SELECT i.id FROM inscription_universitaire i
                    WHERE i.filiere_id=f.id AND i.annee_universitaire_id=y.id)))) AS soutenances
FROM filiere f CROSS JOIN annee_universitaire y CROSS JOIN filters t
WHERE f.code IN ('IID','GI') ORDER BY f.code, y.id, t.type_stage;
