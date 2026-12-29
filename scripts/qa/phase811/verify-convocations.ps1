#Requires -Version 7
param(
    [Parameter(Mandatory)][string]$RunDirectory,
    [Parameter(Mandatory)][string]$Docker,
    [switch]$VerifyDeliveryOnly
)
$ErrorActionPreference = 'Stop'
$project = 'stageensa-phase811-reprise'
$options = @('compose','--project-name',$project,'--env-file',"$RunDirectory/compose-reprise.env",
    '--profile','demo','-f',(Resolve-Path docker-compose.yml).Path,'-f',"$RunDirectory/compose-reprise.override.yml")
$evidence = Get-Content -LiteralPath "$RunDirectory/compose-f64-http.log" |
    ForEach-Object { $_ | ConvertFrom-Json -ErrorAction SilentlyContinue } |
    Where-Object defenseId | Select-Object -First 1
$id = [long]$evidence.defenseId
if ($id -lt 1) { throw 'Aucune soutenance applicative créée dans la recette.' }
$key = "SOUTENANCE_PLANIFIEE_${id}_1_"
function Query([string]$sql) {
    $reply = $sql | & $Docker @options exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -NBr -uroot "$MYSQL_DATABASE"'
    if ($LASTEXITCODE) { throw 'Lecture MySQL en échec.' }
    $reply
}

$expected = @(Query @"
select e.email from (
  select ce.email from soutenance s join convention c on c.id=s.convention_id
  join candidature a on a.id=c.candidature_id join etudiant t on t.id=a.etudiant_id
  join compte ce on ce.id=t.compte_id where s.id=$id
  union all
  select ce.email from membre_jury j join enseignant t on t.id=j.enseignant_id
  join compte ce on ce.id=t.compte_id where j.soutenance_id=$id
) e order by e.email;
"@)
if ($expected.Count -ne 4 -or ($expected | Sort-Object -Unique).Count -ne 4) { throw "Le jury et l’étudiant doivent fournir quatre destinataires distincts." }

function Snapshot {
    $sql = "select json_array(destinataire_email,statut,tentatives,hex(convert(corps using utf8mb4))) from notification_outbox " +
        "where left(dedup_key,length('$key'))='$key' order by destinataire_email"
    @(Query $sql | ForEach-Object { ,@($_ | ConvertFrom-Json) })
}
$entries = @(Snapshot)
if ((($entries | ForEach-Object { $_[0] }) -join ',') -cne ($expected -join ',')) { throw 'Destinataires outbox incorrects.' }
$internal = @(Query @"
select json_array(c.email,hex(convert(n.message using utf8mb4))) from notification n join compte c on c.id=n.destinataire_compte_id
where n.type_evenement='SOUTENANCE_PLANIFIEE' and right(n.message,length('#soutenances/$id'))='#soutenances/$id'
order by c.email
"@ | ForEach-Object { ,@($_ | ConvertFrom-Json) })
if ((($internal | ForEach-Object { $_[0] }) -join ',') -cne ($expected -join ',')) { throw 'Destinataires internes incorrects.' }
for ($i = 0; $i -lt 4; $i++) {
    if ($internal[$i][1] -cne $entries[$i][3]) { throw 'Messages internes et outbox différents.' }
}

if (!$VerifyDeliveryOnly) {
    if (($entries | Where-Object { $_[1] -eq 'EN_ATTENTE' -and $_[2] -eq 0 }).Count -ne 4) {
        throw 'Les quatre convocations doivent être en attente sans tentative avant la coupure.'
    }
    & $Docker @options stop mailpit
    if ($LASTEXITCODE) { throw 'Arrêt du Mailpit de recette en échec.' }

    try {
        # Le dump contient plusieurs centaines de messages. Isoler les quatre messages
        # réels en tête de la file ne modifie que leur priorité sur cette copie.
        $moved = [int](Query @"
update notification_outbox
join (select min(created_at) first_at from notification_outbox where statut='EN_ATTENTE') pending
set created_at=timestampadd(MICROSECOND,-1,pending.first_at)
where statut='EN_ATTENTE' and tentatives=0 and left(dedup_key,length('$key'))='$key';
select row_count();
"@)
        if ($moved -ne 4) { throw 'Le lot de convocation a changé avant la mise en tête de la file.' }
        for ($i = 0; $i -lt 55; $i++) {
            $entries = @(Snapshot)
            if (($entries | Where-Object { $_[1] -eq 'EN_ATTENTE' -and $_[2] -gt 0 }).Count -eq 4) { break }
            Start-Sleep -Seconds 2
        }
        if (($entries | Where-Object { $_[1] -eq 'EN_ATTENTE' -and $_[2] -gt 0 }).Count -ne 4) {
            throw "Les quatre tentatives en panne n’ont pas été observées."
        }
        "PASS quatre convocations en attente après l’échec SMTP réel"
    } finally {
        & $Docker @options start mailpit
    }
    if ($LASTEXITCODE) { throw 'Démarrage du Mailpit de recette en échec.' }
}

for ($i = 0; $i -lt 50; $i++) {
    $entries = @(Snapshot)
    if (($entries | Where-Object { $_[1] -eq 'ENVOYEE' }).Count -eq 4) { break }
    Start-Sleep -Seconds 2
}
if (($entries | Where-Object { $_[1] -eq 'ENVOYEE' -and $_[2] -gt 0 }).Count -ne 4) {
    throw 'Les quatre convocations doivent avoir été remises après au moins un échec.'
}

function Verify-Mailpit {
    foreach ($entry in $entries) {
        $recipient = $entry[0]
        $needle = [uri]::EscapeDataString("to:$recipient")
        $result = Invoke-RestMethod "http://127.0.0.1:38085/api/v1/search?query=$needle" -TimeoutSec 10
        $copies = @(foreach ($item in $result.messages) {
            if ($item.Subject -eq '[StageENSA] Soutenance PFE') {
                $message = Invoke-RestMethod "http://127.0.0.1:38085/api/v1/message/$($item.ID)" -TimeoutSec 10
                if ($message.Text -match "(?m)#soutenances/$id\s*$") { $message }
            }
        })
        $expectedText = [Text.Encoding]::UTF8.GetString([Convert]::FromHexString($entry[3]))
        if ($copies.Count -ne 1 -or $copies[0].To.Count -ne 1 -or $copies[0].To[0].Address -cne $recipient -or
            $copies[0].Text.Trim().Replace("`r`n", "`n") -cne $expectedText.Trim().Replace("`r`n", "`n")) {
            throw "Contenu ou remise inattendus pour $recipient."
        }
    }
}
Verify-Mailpit
'PASS quatre destinataires, contenu exact et une remise par personne observée dans Mailpit'
Start-Sleep -Seconds 34
Verify-Mailpit
'PASS nombre de remises inchangé au second contrôle'
