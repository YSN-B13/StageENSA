#Requires -Version 7
param(
    [Parameter(Mandatory)][string]$Directory,
    [Parameter(Mandatory)][string]$Docker,
    [switch]$DeliveryOnly
)
$ErrorActionPreference = 'Stop'
$container = 'stageensa-rg44-mailpit'
$base = 'http://127.0.0.1:38089'
$label = & $Docker inspect --format '{{index .Config.Labels "stageensa.qa"}}' $container
if ($LASTEXITCODE -or $label -cne 'rg44') { throw 'Conteneur de recette SMTP inattendu.' }

function Wait-State([string]$Expected) {
    for ($i = 0; $i -lt 300; $i++) {
        $file = Join-Path $Directory 'state'
        if ((Test-Path -LiteralPath $file) -and (Get-Content -LiteralPath $file -Raw) -ceq $Expected) { return }
        Start-Sleep -Seconds 2
    }
    throw "État du scénario non atteint : $Expected."
}

function Mailpit([string]$Resource) {
    Invoke-RestMethod "$base/api/v1/$Resource" -TimeoutSec 15
}

function Fingerprint([string]$Recipient, [string]$Subject, [string]$Body) {
    ConvertTo-Json -InputObject @($Recipient, $Subject, $Body.Replace("`r`n", "`n").TrimEnd("`n")) -Compress
}

if (!$DeliveryOnly) { Wait-State 'ready' }
$events = @(Get-Content -Raw -LiteralPath (Join-Path $Directory 'manifest.json') | ConvertFrom-Json)
$expected = [Collections.Generic.Dictionary[string,string]]::new([StringComparer]::Ordinal)
foreach ($event in $events) {
    foreach ($row in $event.messages) {
        $key = Fingerprint $row.recipient $row.subject $row.body
        $expected.Add($key, $event.event)
    }
}
if ($events.Count -ne 30) { throw 'Le manifeste doit couvrir les 30 types.' }

if (!$DeliveryOnly) {
    if ((Mailpit 'messages').total -ne 0) { throw 'La boîte de recette doit être vide.' }
    & $Docker stop $container
    if ($LASTEXITCODE) { throw 'Arrêt du Mailpit de recette en échec.' }
    try {
        Set-Content -LiteralPath (Join-Path $Directory 'outage') -Value 'go'
        Wait-State 'outage-verified'
        "PASS panne avant remise, $($expected.Count) messages en attente avec une tentative par message"
    } finally {
        & $Docker start $container
        if ($LASTEXITCODE) { throw 'Relance du Mailpit de recette en échec.' }
    }
    for ($i = 0; $i -lt 35; $i++) {
        try { $null = Mailpit 'messages'; break } catch { Start-Sleep -Seconds 1 }
    }
    if ((Mailpit 'messages').total -ne 0) { throw 'Des messages sont présents avant la reprise.' }
    Set-Content -LiteralPath (Join-Path $Directory 'restore') -Value 'go'
}
Wait-State 'restore-verified'

function Read-VerifiedInbox {
    $response = Mailpit 'messages?limit=100'
    if ($response.total -ne $expected.Count -or @($response.messages).Count -ne $expected.Count) {
        throw "Nombre total de remises incorrect : $($response.total), attendu $($expected.Count)."
    }
    $seen = [Collections.Generic.HashSet[string]]::new([StringComparer]::Ordinal)
    $evidence = foreach ($item in $response.messages) {
        $message = Mailpit "message/$($item.ID)"
        if ($message.To.Count -ne 1 -or $message.Cc.Count -ne 0 -or $message.Bcc.Count -ne 0) {
            throw 'Destinataires multiples dans un message attendu comme unitaire.'
        }
        $key = Fingerprint $message.To[0].Address $message.Subject $message.Text
        if (!$expected.ContainsKey($key) -or !$seen.Add($key)) {
            throw "Message inattendu ou dupliqué : $($item.ID)."
        }
        [pscustomobject]@{ event=$expected[$key]; recipient=$message.To[0].Address; id=$item.ID; key=$key }
    }
    @($evidence)
}

$first = @(Read-VerifiedInbox)
$first | Sort-Object event,recipient | ConvertTo-Json -Depth 4 | Set-Content -Encoding utf8 (Join-Path $Directory 'mailpit.json')
Set-Content -LiteralPath (Join-Path $Directory 'recheck') -Value 'go'
Wait-State 'recheck-verified'
$second = @(Read-VerifiedInbox)
if (Compare-Object ($first.id | Sort-Object) ($second.id | Sort-Object)) { throw 'Les identifiants Mailpit ont changé après deux passages.' }
$first | Group-Object event | Sort-Object Name | ForEach-Object {
    [pscustomobject]@{ evenement=$_.Name; remis=$_.Count; panne='PASS'; reprise='PASS'; doublons=0 }
} | Tee-Object -Variable results | Format-Table -AutoSize
$results | ConvertTo-Json | Set-Content -Encoding utf8 (Join-Path $Directory 'result.json')
"PASS $($events.Count) types et $($first.Count) messages, mêmes remises après deux passages supplémentaires"
