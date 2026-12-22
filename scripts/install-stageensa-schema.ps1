#Requires -Version 7
[CmdletBinding()]
param(
    [Parameter(Mandatory)][string]$Mysql,
    [Parameter(Mandatory)][string]$ClientOptions,
    [Parameter(Mandatory)][ValidatePattern('^stageensa_[a-z0-9_]+$')][string]$Database
)

$ErrorActionPreference = 'Stop'
$client = (Resolve-Path -LiteralPath $Mysql).Path
$optionsFile = (Resolve-Path -LiteralPath $ClientOptions).Path
$root = Split-Path $PSScriptRoot -Parent
$connect = @("--defaults-extra-file=$optionsFile", '--default-character-set=utf8mb4', '--batch',
    '--skip-column-names', "--database=$Database")

$state = & $client @connect -e "SELECT DATABASE(); SELECT COUNT(*) FROM information_schema.tables WHERE TABLE_SCHEMA=DATABASE();"
if ($LASTEXITCODE -or $state[0] -cne $Database -or $state[1] -ne '0') {
    throw 'Sélectionnez une base StageENSA déjà créée et vide.'
}
$steps = 'V1__schema.sql', 'V1.1__referentiels.sql', 'V2__schema.sql', 'V3__schema.sql', 'V4__schema.sql', 'V5__schema.sql', 'V6__schema.sql', 'V7__schema.sql'
foreach ($step in $steps) {
    Get-Content -LiteralPath (Join-Path $root "backend/src/main/resources/db/migration/$step") -Raw -Encoding utf8 | & $client @connect
    if ($LASTEXITCODE) {
        throw "Échec de $step. Vérifiez les instructions déjà appliquées avant de reprendre."
    }
    Write-Output "$step appliqué."
}

& $client @connect -e "SELECT DATABASE(), VERSION(); SELECT COUNT(*) FROM information_schema.tables WHERE TABLE_SCHEMA=DATABASE();"
if ($LASTEXITCODE) { throw 'Le contrôle final du schéma a échoué.' }
