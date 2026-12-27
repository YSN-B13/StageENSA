WITH
scope AS (
    SELECT f.id AS track_id, f.code, y.id AS year_id, y.libelle
    FROM filiere f CROSS JOIN annee_universitaire y
),
student_year AS (
    SELECT track_id, year_id, count(*) AS total FROM (
        SELECT DISTINCT filiere_id AS track_id, annee_universitaire_id AS year_id, etudiant_id
        FROM inscription_universitaire
    ) students GROUP BY track_id, year_id
),
stage AS (
    SELECT i.filiere_id AS track_id, i.annee_universitaire_id AS year_id, i.etudiant_id,
           c.id, c.statut, c.encadrant_id
    FROM convention c JOIN candidature a ON a.id=c.candidature_id
    JOIN inscription_universitaire i ON i.id=a.inscription_id
),
stage_stats AS (
    SELECT track_id, year_id, count(*) AS agreements,
           count(DISTINCT IF(statut='SIGNEE',etudiant_id,NULL)) AS placed,
           sum(statut='A_VALIDER') AS pending
    FROM stage GROUP BY track_id,year_id
),
offers AS (
    SELECT t.filiere_id AS track_id, o.annee_universitaire_id AS year_id, o.id, o.ville, e.secteur
    FROM offre o JOIN offre_filiere t ON t.offre_id=o.id JOIN entreprise e ON e.id=o.entreprise_id
),
sectors AS (SELECT track_id, year_id, secteur, count(*) n FROM offers GROUP BY track_id,year_id,secteur),
cities AS (SELECT track_id, year_id, ville, count(*) n FROM offers GROUP BY track_id,year_id,ville),
applications AS (
    SELECT i.filiere_id AS track_id, i.annee_universitaire_id AS year_id, a.statut, count(*) n
    FROM candidature a JOIN inscription_universitaire i ON i.id=a.inscription_id
    GROUP BY i.filiere_id, i.annee_universitaire_id, a.statut
),
teachers AS (
    SELECT s.track_id,s.year_id,concat(c.prenom,' ',c.nom) AS label,count(DISTINCT s.etudiant_id) n
    FROM stage s JOIN enseignant e ON e.id=s.encadrant_id JOIN compte c ON c.id=e.compte_id
    WHERE s.statut IN ('VALIDEE','SIGNEE') GROUP BY s.track_id,s.year_id,c.id,c.prenom,c.nom
)
SELECT JSON_OBJECT(
    'track',s.code,'year',s.year_id,'libelle',s.libelle,
    'students',coalesce(y.total,0),'placements',coalesce(k.placed,0),'pending',coalesce(k.pending,0),
    'agreements',coalesce(k.agreements,0),
    'offers',(SELECT count(*) FROM offers x WHERE x.track_id=s.track_id AND x.year_id=s.year_id),
    'defenses',(SELECT count(*) FROM stage v JOIN soutenance d ON d.convention_id=v.id
                WHERE v.track_id=s.track_id AND v.year_id=s.year_id),
    'sectors',coalesce((SELECT JSON_OBJECTAGG(secteur,n) FROM sectors x WHERE x.track_id=s.track_id AND x.year_id=s.year_id),JSON_OBJECT()),
    'cities',coalesce((SELECT JSON_OBJECTAGG(ville,n) FROM cities x WHERE x.track_id=s.track_id AND x.year_id=s.year_id),JSON_OBJECT()),
    'applications',coalesce((SELECT JSON_OBJECTAGG(statut,n) FROM applications x WHERE x.track_id=s.track_id AND x.year_id=s.year_id),JSON_OBJECT()),
    'teachers',coalesce((SELECT JSON_OBJECTAGG(label,n) FROM teachers x WHERE x.track_id=s.track_id AND x.year_id=s.year_id),JSON_OBJECT())
)
FROM scope s LEFT JOIN student_year y ON y.track_id=s.track_id AND y.year_id=s.year_id
LEFT JOIN stage_stats k ON k.track_id=s.track_id AND k.year_id=s.year_id
ORDER BY s.code,s.year_id;
