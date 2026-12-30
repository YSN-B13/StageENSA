#Requires -Version 7
[CmdletBinding()]
param(
    [Parameter(Mandatory)][ValidatePattern('^http://127\.0\.0\.1:\d+(?:/stageensa)?$')][string]$Base,
    [Parameter(Mandatory)][string]$Mysql,
    [Parameter(Mandatory)][string]$ClientOptions,
    [Parameter(Mandatory)][pscredential[]]$Coordinators,
    [Parameter(Mandatory)][pscredential[]]$OtherRoles,
    [ValidateSet('stageensa_rc_multifiliere','stageensa_qa811','stageensa_perf82','stageensa_restore83')][string]$Schema = 'stageensa_rc_multifiliere'
)

$ErrorActionPreference = 'Stop'
$client = (Resolve-Path -LiteralPath $Mysql).Path
$options = (Resolve-Path -LiteralPath $ClientOptions).Path
function Invoke-Reference([string]$Sql) {
    & $client "--defaults-file=$options" "--database=$Schema" --default-character-set=utf8mb4 -BNr "--execute=$Sql"
    if ($LASTEXITCODE) { throw 'Échec de la référence SQL.' }
}

function Open-Session([pscredential]$Credential) {
    $session = [Microsoft.PowerShell.Commands.WebRequestSession]::new()
    $csrf = Invoke-RestMethod "$Base/api/v1/auth/csrf" -WebSession $session -TimeoutSec 12
    $body = @{email=$Credential.UserName;password=$Credential.GetNetworkCredential().Password} | ConvertTo-Json -Compress
    Invoke-RestMethod "$Base/api/v1/auth/login" -Method Post -ContentType 'application/json' -Body $body -WebSession $session -Headers @{$csrf.headerName=$csrf.token} -TimeoutSec 12 | Out-Null
    $session
}

$resources = [ordered]@{
    'students-without-internship' = 'numero;nom;prenom'
    'conventions' = 'numero;nom;prenom;statut;date_debut;date_fin'
    'defenses' = 'id;numero;nom;prenom;salle;date_heure_debut;date_heure_fin'
}
$scopes = @(Invoke-Reference @'
select concat(c.email,':',q.filiere_id) from coordinateur q join compte c on c.id=q.compte_id where c.actif;
'@)
$years = @(Invoke-Reference 'select id from annee_universitaire order by id;')
if ($scopes.Count -ne 2 -or $Coordinators.Count -ne 2 -or $OtherRoles.Count -ne 3 -or $years.Count -lt 3) {
    throw 'La fixture doit fournir deux coordinateurs, les trois autres rôles et plusieurs années.'
}
$yearStates = @(Invoke-Reference 'select distinct concat(active,cloturee) from annee_universitaire;')
if ($yearStates -notcontains '10' -or $yearStates -notcontains '01') {
    throw 'La référence doit inclure une année active et une année archivée.'
}
$utf8 = [System.Text.UTF8Encoding]::new($false, $true)

function Normalize-Cells([object[]]$Cells, [string]$Resource, [bool]$Reference) {
    $result = for ($i=0; $i -lt $Cells.Count; $i++) {
        $value = [string]$Cells[$i]
        if ($Resource -eq 'defenses' -and $i -ge 5 -and $value) {
            $value = [datetime]::Parse($value, [Globalization.CultureInfo]::InvariantCulture).ToString('yyyy-MM-dd HH:mm:ss.ffffff')
        }
        if ($Reference -and $value -match '^(\s*[=+\-@]|[\t\r\n])') { $value = "'" + $value }
        $value
    }
    ConvertTo-Json -InputObject @($result) -Compress
}

$coordTracks = @()
$special = $false
$empty = 0
foreach ($credential in $Coordinators) {
    $scope = @($scopes | Where-Object { ($_ -split ':',2)[0] -ceq $credential.UserName })
    if ($scope.Count -ne 1) { throw 'Périmètre du coordinateur absent ou ambigu.' }
    $track = [long]($scope[0] -split ':',2)[1]
    $coordTracks += $track
    $session = Open-Session $credential
    foreach ($year in $years) {
        $yearId = [long]$year
        foreach ($resource in $resources.Keys) {
            $sql = switch ($resource) {
                'students-without-internship' { @"
select json_array(e.numero_etudiant,c.nom,c.prenom) from etudiant e join compte c on c.id=e.compte_id
join inscription_universitaire i on i.etudiant_id=e.id
left join (select distinct a.inscription_id from candidature a join convention cv on cv.candidature_id=a.id
where cv.statut='SIGNEE') signe on signe.inscription_id=i.id
where i.annee_universitaire_id=$yearId and i.filiere_id=$track and signe.inscription_id is null;
"@ }
                'conventions' { @"
select json_array(cv.numero,c.nom,c.prenom,cv.statut,cast(cv.date_debut as char),cast(cv.date_fin as char))
from inscription_universitaire i join etudiant e on e.id=i.etudiant_id join compte c on c.id=e.compte_id
join candidature a on a.inscription_id=i.id join convention cv on cv.candidature_id=a.id
where i.annee_universitaire_id=$yearId and i.filiere_id=$track;
"@ }
                'defenses' { @"
select json_array(cast(d.id as char),cv.numero,c.nom,c.prenom,s.code,
date_format(d.date_heure_debut,'%Y-%m-%d %H:%i:%s.%f'),date_format(d.date_heure_fin,'%Y-%m-%d %H:%i:%s.%f'))
from inscription_universitaire i join etudiant e on e.id=i.etudiant_id join compte c on c.id=e.compte_id
join candidature a on a.inscription_id=i.id join convention cv on cv.candidature_id=a.id
join soutenance d on d.convention_id=cv.id join salle s on s.id=d.salle_id
where i.annee_universitaire_id=$yearId and i.filiere_id=$track;
"@ }
            }
            $expected = @(Invoke-Reference $sql | ForEach-Object {
                Normalize-Cells (ConvertFrom-Json -InputObject $_ -NoEnumerate) $resource $true
            } | Sort-Object -CaseSensitive)
            $reply = Invoke-WebRequest "$Base/api/v1/exports/${resource}?anneeId=$yearId" -WebSession $session -TimeoutSec 15
            $bytes = $reply.RawContentStream.ToArray()
            if ($bytes.Length -lt 3 -or $bytes[0] -ne 0xef -or $bytes[1] -ne 0xbb -or $bytes[2] -ne 0xbf) {
                throw "BOM UTF-8 manquant pour $resource."
            }
            $csv = $utf8.GetString($bytes)
            $reader = [Microsoft.VisualBasic.FileIO.TextFieldParser]::new([IO.StringReader]::new($csv.TrimStart([char]0xfeff)))
            $reader.SetDelimiters(';')
            $reader.HasFieldsEnclosedInQuotes = $true
            $reader.TrimWhiteSpace = $false
            try {
                if (($reader.ReadFields() -join ';') -cne $resources[$resource]) { throw "Colonnes inattendues pour $resource." }
                $actual = @(while (-not $reader.EndOfData) {
                    $cells = $reader.ReadFields()
                    if ($cells -contains "'=Épreuve; `"recette`"" -and $cells -contains 'Élodie') { $special = $true }
                    Normalize-Cells $cells $resource $false
                })
            } finally { $reader.Dispose() }
            if ((($actual | Sort-Object -CaseSensitive) -join "`n") -cne ($expected -join "`n")) {
                Compare-Object -ReferenceObject $expected -DifferenceObject $actual -CaseSensitive |
                    ForEach-Object { Write-Verbose "$($_.SideIndicator) $($_.InputObject)" }
                throw "Lignes divergentes pour $resource, filière $track, année $yearId."
            }
            if ($actual.Count -eq 0) { $empty++ }
            "$resource, filière $track, année $yearId : $($actual.Count) ligne(s) conformes"
        }
    }
}
foreach ($resource in $resources.Keys) {
    $response = Invoke-WebRequest "$Base/api/v1/exports/${resource}?anneeId=$($years[0])" -SkipHttpErrorCheck -TimeoutSec 15
    if ($response.StatusCode -ne 401) { throw "L’export $resource doit exiger une session." }
}
if (@($coordTracks | Sort-Object -Unique).Count -ne 2 -or -not $special -or $empty -eq 0) {
    throw 'Isolation, accents, neutralisation ou cas vide insuffisamment exercés.'
}
foreach ($credential in $OtherRoles) {
    $session = Open-Session $credential
    foreach ($resource in $resources.Keys) {
        $response = Invoke-WebRequest "$Base/api/v1/exports/${resource}?anneeId=$($years[0])" -WebSession $session -SkipHttpErrorCheck -TimeoutSec 15
        if ($response.StatusCode -ne 403) { throw "L’export $resource doit être interdit à ce rôle." }
    }
}
