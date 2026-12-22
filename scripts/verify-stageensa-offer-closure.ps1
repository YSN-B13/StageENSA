#Requires -Version 7
[CmdletBinding()]
param(
    [Parameter(Mandatory)][string]$Mysql,
    [Parameter(Mandatory)][string]$ClientOptions,
    [Parameter(Mandatory)][ValidatePattern('^stageensa_rc_[a-z0-9_]+$')][string]$Database,
    [Parameter(Mandatory)][ValidateRange(1, [long]::MaxValue)][long]$OfferId,
    [ValidateRange(10, 240)][int]$TimeoutSeconds = 125
)

$ErrorActionPreference = 'Stop'
$client = (Resolve-Path -LiteralPath $Mysql).Path
$options = (Resolve-Path -LiteralPath $ClientOptions).Path
$connection = @("--defaults-file=$options", "--database=$Database", '--batch', '--skip-column-names')

function Read-Sql([string]$Sql) {
    & $client @connection -e $Sql
    if ($LASTEXITCODE) { throw 'La commande MySQL de recette a échoué.' }
}

$fixture = Read-Sql @"
select count(*) from offre o join annee_universitaire y on y.id=o.annee_universitaire_id
where o.id=$OfferId and o.statut='PUBLIEE' and o.nb_places>1 and not y.cloturee
  and o.date_limite>current_date and (select count(*) from candidature a
  where a.offre_id=o.id and a.statut='CONFIRMEE')=1
  and not exists (select 1 from notification_outbox where dedup_key='CLOTURE_OFFRE_$OfferId');
"@
if ($fixture -ne '1') { throw "L’offre de recette doit être publiée, non échue et avoir une seule confirmation." }
if ((Read-Sql 'select @@performance_schema;') -ne '1') { throw 'performance_schema est requis.' }

$info = [System.Diagnostics.ProcessStartInfo]::new($client)
foreach ($arg in $connection + '--unbuffered') { $info.ArgumentList.Add($arg) }
$info.UseShellExecute = $false
$info.RedirectStandardInput = $true
$info.RedirectStandardOutput = $true
$lock = [System.Diagnostics.Process]::Start($info)
try {
    # La capacité devient visible aux deux sélections. Le verrou suivant retient leurs mises à jour.
    $lock.StandardInput.WriteLine(@"
update offre set nb_places=1 where id=$OfferId and statut='PUBLIEE';
start transaction;
select concat('VERROU:',connection_id()) from offre where id=$OfferId and statut='PUBLIEE' for update;
"@)
    $line = $lock.StandardOutput.ReadLineAsync().WaitAsync([TimeSpan]::FromSeconds(12)).GetAwaiter().GetResult()
    if ($line -notmatch '^VERROU:(\d+)$') { throw "Le verrou de recette n’a pas été acquis." }
    $blockingConnection = [long]$Matches[1]
    $timer = [Diagnostics.Stopwatch]::StartNew()
    $hosts = @()
    do {
        $hosts = @(Read-Sql @"
select distinct p.host from performance_schema.data_lock_waits w
join performance_schema.data_locks b on b.engine_lock_id=w.blocking_engine_lock_id
join performance_schema.threads t on t.thread_id=w.blocking_thread_id
join performance_schema.threads r on r.thread_id=w.requesting_thread_id
join information_schema.processlist p on p.id=r.processlist_id
where t.processlist_id=$blockingConnection and b.object_schema='$Database'
  and b.object_name='offre' and p.info like '%for update%';
"@)
        if ($hosts.Count -ge 2) { break }
        Start-Sleep -Milliseconds 500
    } while ($timer.Elapsed.TotalSeconds -lt $TimeoutSeconds)
    if ($hosts.Count -ne 2) { throw "Deux workers attendus. Connexions bloquées observées : $($hosts.Count)." }
    $hosts | ForEach-Object { "Worker MySQL bloqué : $_" }
} finally {
    if (-not $lock.HasExited) {
        $lock.StandardInput.WriteLine('rollback;')
        $lock.StandardInput.Close()
        if (-not $lock.WaitForExit(10000)) { $lock.Kill() }
    }
    $lock.Dispose()
}

for ($attempt = 0; $attempt -lt 20; $attempt++) {
    $result = Read-Sql @"
select concat(statut,':',nb_places,':', (select count(*) from candidature
where offre_id=$OfferId and statut='CONFIRMEE'),':',
(select count(*) from notification_outbox where dedup_key='CLOTURE_OFFRE_$OfferId'))
from offre where id=$OfferId;
"@
    if ($result -eq 'CLOTUREE:1:1:1') {
        "Offre $OfferId : $result"
        exit 0
    }
    Start-Sleep -Milliseconds 500
}
throw "État inattendu après la concurrence : $result"
