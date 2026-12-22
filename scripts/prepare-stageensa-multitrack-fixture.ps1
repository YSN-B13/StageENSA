#Requires -Version 7
[CmdletBinding()]
param(
    [Parameter(Mandatory)][string]$Mysql,
    [Parameter(Mandatory)][string]$ClientOptions,
    [Parameter(Mandatory)][string]$CoordinatorHashFile
)

$ErrorActionPreference = 'Stop'
$client = (Resolve-Path -LiteralPath $Mysql).Path
$options = (Resolve-Path -LiteralPath $ClientOptions).Path
$hash = (Get-Content -LiteralPath $CoordinatorHashFile -Raw).Trim()
if ($hash -notmatch '^\$2[aby]\$[0-9]{2}\$[./A-Za-z0-9]{53}$') { throw 'Empreinte BCrypt invalide.' }

# Exécuter uniquement sur une copie du jeu fictif RC, restaurée avec ses documents.
$connection = @("--defaults-file=$options", '--database=stageensa_rc_multifiliere',
    '--default-character-set=utf8mb4', '--batch', '--skip-column-names')
function Invoke-FixtureSql([string]$Sql) {
    $Sql | & $client @connection
    if ($LASTEXITCODE) { throw 'Erreur MySQL pendant la préparation de la fixture.' }
}

$state = @(Invoke-FixtureSql @'
select database(),count(distinct filiere_id) from inscription_universitaire;
select count(*) from compte where email not like '%@example.test';
select count(distinct y.cloturee) from proces_verbal p join soutenance d on d.id=p.soutenance_id
join convention cv on cv.id=d.convention_id join candidature a on a.id=cv.candidature_id
join inscription_universitaire i on i.id=a.inscription_id join annee_universitaire y on y.id=i.annee_universitaire_id;
select count(distinct soutenance_id) from proces_verbal;
select count(distinct cloturee) from annee_universitaire;
'@)
if ($state.Count -ne 5 -or $state[0] -cne "stageensa_rc_multifiliere`t1" -or $state[1] -ne '0' -or
        [int]$state[2] -lt 1 -or [int]$state[3] -lt 2 -or $state[4] -ne '2') {
    throw 'Une copie du RC fictif, avec une filière étudiante et deux soutenances, est requise.'
}

Invoke-FixtureSql @"
start transaction;
set @track_source=(select min(filiere_id) from inscription_universitaire);
set @track_target=(select min(id) from filiere where actif and id<>@track_source);
create temporary table recette_inscriptions (id bigint unsigned primary key);
insert into recette_inscriptions
select id from (
  select i.id,row_number() over(partition by y.cloturee order by i.id) as rang
  from inscription_universitaire i join annee_universitaire y on y.id=i.annee_universitaire_id
) ordered where mod(rang,2)=0;
update inscription_universitaire i join recette_inscriptions r on r.id=i.id set i.filiere_id=@track_target;
insert into offre_filiere(offre_id,filiere_id)
select distinct a.offre_id,@track_target from candidature a
join recette_inscriptions r on r.id=a.inscription_id
where not exists (select 1 from offre_filiere f where f.offre_id=a.offre_id and f.filiere_id=@track_target);
insert into compte(email,password_hash,role,nom,prenom,actif,created_at,updated_at)
values ('coord-filiere-b@example.test','$hash','COORDINATEUR','Recette','Filière B',true,utc_timestamp(6),utc_timestamp(6));
insert into coordinateur(compte_id,filiere_id) values (last_insert_id(),@track_target);
set @csv_student=(select min(i.etudiant_id) from inscription_universitaire i
  join annee_universitaire y on y.id=i.annee_universitaire_id
  where i.filiere_id=@track_target and not y.cloturee and not exists (
    select 1 from candidature a join convention cv on cv.candidature_id=a.id where a.inscription_id=i.id));
update compte c join etudiant s on s.compte_id=c.id
set c.nom='=Épreuve; "recette"', c.prenom='Élodie' where s.id=@csv_student;
insert into annee_universitaire(libelle,date_debut,date_fin,active,cloturee,cloturee_at)
values ('2098-2099 vide','2098-09-01','2099-08-31',false,true,utc_timestamp(6));
commit;
select i.filiere_id,y.cloturee,count(*) from inscription_universitaire i
join annee_universitaire y on y.id=i.annee_universitaire_id group by i.filiere_id,y.cloturee;
select i.filiere_id,count(distinct d.id),count(*) from proces_verbal p
join soutenance d on d.id=p.soutenance_id join convention cv on cv.id=d.convention_id
join candidature a on a.id=cv.candidature_id join inscription_universitaire i on i.id=a.inscription_id
group by i.filiere_id;
"@
