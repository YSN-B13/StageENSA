#Requires -Version 7
[CmdletBinding()]
param(
    [Parameter(Mandatory)][string]$MysqlBin,
    [Parameter(Mandatory)][string]$ClientOptions,
    [Parameter(Mandatory)][string]$PrivateDocuments,
    [Parameter(Mandatory)][string]$Destination
)

$ErrorActionPreference = 'Stop'
$bin = (Resolve-Path -LiteralPath $MysqlBin).Path
$credentials = (Resolve-Path -LiteralPath $ClientOptions).Path
$documents = (Resolve-Path -LiteralPath $PrivateDocuments).Path
$output = $ExecutionContext.SessionState.Path.GetUnresolvedProviderPathFromPSPath($Destination)
$relativeOutput = [IO.Path]::GetRelativePath($documents,$output)
if (Test-Path -LiteralPath $output) { throw 'Choisissez un répertoire de sauvegarde inédit.' }
if (-not [IO.Path]::IsPathRooted($relativeOutput) -and -not $relativeOutput.StartsWith("..$([IO.Path]::DirectorySeparatorChar)")) {
    throw 'Le dossier de sauvegarde doit se trouver hors du stockage des documents.'
}

$target = & "$bin/mysql.exe" "--defaults-extra-file=$credentials" --database=stageensa_demo --batch --skip-column-names -e 'SELECT DATABASE();'
if ($LASTEXITCODE -or $target -cne 'stageensa_demo') { throw 'La base de démonstration est inaccessible.' }

$backup = New-Item -ItemType Directory -Path $output
$dump = Join-Path $backup.FullName 'stageensa_demo.sql'
$copy = Join-Path $backup.FullName 'documents-prives'
& "$bin/mysqldump.exe" "--defaults-extra-file=$credentials" --single-transaction --skip-lock-tables --no-tablespaces --set-gtid-purged=OFF --skip-add-drop-table "--result-file=$dump" stageensa_demo
if ($LASTEXITCODE -or -not (Select-String -LiteralPath $dump -Pattern '^-- Dump completed on ' -Quiet)) {
    throw 'Sauvegarde SQL incomplète.'
}

Copy-Item -LiteralPath $documents -Destination $copy -Recurse
$hashes = foreach ($file in Get-ChildItem -LiteralPath $copy -File -Recurse) {
    $relative = [IO.Path]::GetRelativePath($copy,$file.FullName)
    [pscustomobject]@{ fichier=$relative; sha256=(Get-FileHash -LiteralPath $file.FullName).Hash }
}
$hashes | Export-Csv -LiteralPath (Join-Path $backup.FullName 'documents-sha256.csv') -Encoding utf8
Write-Output $backup.FullName
