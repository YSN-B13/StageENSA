param(
    [Parameter(Mandatory)] [uri] $BaseUrl,
    [Parameter(Mandatory)] [string] $CoordinatorEmail,
    [Parameter(Mandatory)] [securestring] $CoordinatorPassword,
    [Parameter(Mandatory)] [securestring] $DemoPassword,
    [Parameter(Mandatory)] [ValidatePattern('^[a-z0-9]{2,12}$')] [string] $Batch,
    [Parameter(Mandatory)] [string] $PdfPath
)

$ErrorActionPreference = 'Stop'
$contextPath = $BaseUrl.AbsolutePath.TrimEnd('/')
if (!$BaseUrl.IsLoopback -or $BaseUrl.Scheme -notin ('http', 'https') -or
    $contextPath -notin ('', '/stageensa') -or $BaseUrl.Query -or $BaseUrl.Fragment -or $BaseUrl.UserInfo) {
    throw "Indiquez l’URL locale de la base fictive, à la racine ou sous /stageensa."
}
$api = $BaseUrl.AbsoluteUri.TrimEnd('/') + '/api/v1'
$pdf = Get-Item -LiteralPath $PdfPath
if ($pdf.PSIsContainer -or $pdf.Extension -ne '.pdf') {
    throw "Indiquez un petit PDF fictif pour les deux pièces jointes."
}
$demo = [System.Net.NetworkCredential]::new('', $DemoPassword).Password
$admin = [System.Net.NetworkCredential]::new('', $CoordinatorPassword).Password

function New-Session {
    return [Microsoft.PowerShell.Commands.WebRequestSession]::new()
}

function Invoke-Api($Session, [string] $Path, [string] $Method = 'GET', $Body, $Form) {
    $request = @{ Uri = $api + $Path; Method = $Method; WebSession = $Session; TimeoutSec = 30 }
    if ($Method -ne 'GET') {
        $csrf = Invoke-RestMethod -Uri "$api/auth/csrf" -WebSession $Session -TimeoutSec 15
        $request.Headers = @{}
        $request.Headers[$csrf.headerName] = $csrf.token
    }
    if ($null -ne $Form) {
        $request.Form = $Form
    } elseif ($null -ne $Body) {
        $request.ContentType = 'application/json; charset=utf-8'
        $request.Body = ConvertTo-Json -InputObject $Body -Depth 6 -Compress
    }
    Invoke-RestMethod @request
}

function Connect-Account($Session, [string] $Email, [string] $Password) {
    Invoke-Api $Session '/auth/login' POST @{ email = $Email; password = $Password }
}

$coordinator = New-Session
$profile = Connect-Account $coordinator $CoordinatorEmail $admin
if ($profile.role -ne 'COORDINATEUR') { throw 'Le compte fourni doit être un coordinateur de démonstration.' }
$track = $profile.coordinateur.filiereId
# Les dates du scénario sont relatives afin de conserver une échéance future.
$today = [TimeZoneInfo]::ConvertTimeBySystemTimeZoneId([DateTimeOffset]::UtcNow, 'Morocco Standard Time').Date
$start = $today.AddDays(30)
$deadline = $today.AddDays(18)
$year = @(Invoke-Api $coordinator '/referentials/academic-years' | Where-Object {
    -not $_.cloturee -and $_.active -and $start -ge [datetime]$_.dateDebut -and $start -le [datetime]$_.dateFin
})
if ($year.Count -ne 1) { throw 'Le début proposé doit tomber dans une seule année universitaire active de démonstration.' }

$createdOffers = [Collections.Generic.List[object]]::new()
for ($i = 1; $i -le 10; $i++) {
    $session = New-Session
    $email = "demo.$Batch.entreprise$i@example.test"
    $company = Invoke-Api $session '/auth/register/company' POST @{
        email = $email; password = $demo; nom = 'Contact'; prenom = 'Démo'
        raisonSociale = "Entreprise fictive $i ($Batch)"; secteur = 'Ingénierie'; ville = 'Khouribga'
        responsableNom = 'Responsable fictif'
    }
    $null = Invoke-Api $coordinator "/accounts/$($company.compteId)/approve" POST
    $null = Connect-Account $session $email $demo
    $count = if ($i -le 5) { 3 } else { 2 }
    for ($j = 1; $j -le $count; $j++) {
        $type = if ($j -eq 3) { 'PFE' } elseif ($j -eq 2) { 'STAGE_ETE' } else { 'STAGE_INITIATION' }
        $months = switch ($type) { PFE { 4 }; STAGE_ETE { 2 }; default { 1 } }
        $offer = Invoke-Api $session '/offers' POST @{
            titre = "Stage $j · Entreprise $i ($Batch)"
            description = 'Offre fictive de démonstration StageENSA.'
            typeOffre = $type; dureeMois = $months
            dateDebut = $start.ToString('yyyy-MM-dd'); dateFin = $start.AddMonths($months).ToString('yyyy-MM-dd')
            dateLimite = $deadline.ToString('yyyy-MM-dd'); lieu = 'Technopole'; ville = 'Khouribga'; nbPlaces = 4
            anneeUniversitaireId = $year[0].id; filiereIds = @($track); competenceIds = @()
        }
        $null = Invoke-Api $session "/offers/$($offer.id)/submit" POST
        $createdOffers.Add((Invoke-Api $coordinator "/offers/$($offer.id)/approve" POST))
    }
}

for ($i = 1; $i -le 30; $i++) {
    $session = New-Session
    # La cinquième année permet d’utiliser les offres PFE dans le jeu fictif.
    $email = "demo.$Batch.etudiant$i@example.test"
    $null = Invoke-Api $session '/auth/register/student' POST @{
        email = $email; password = $demo; nom = "Démo $i"; prenom = 'Étudiant'
        numeroEtudiant = "DEMO-$Batch-$i"; filiereId = $track; anneeUniversitaireId = $year[0].id; anneeEtude = 5
    }
    $null = Connect-Account $session $email $demo
    foreach ($index in @((($i - 1) % 25), (($i + 11) % 25))) {
        $offer = $createdOffers[$index]
        $null = Invoke-Api $session '/applications' POST -Form @{
            offreId = [string]$offer.id; cv = $pdf; lettreMotivation = $pdf
            message = 'Je souhaite découvrir les missions proposées dans ce stage fictif.'
        }
    }
}

Write-Output "Lot $Batch créé sur la plateforme de démonstration : 30 étudiants, 10 entreprises, 25 offres publiées et 60 candidatures."
