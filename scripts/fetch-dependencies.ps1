<#
.SYNOPSIS
    Reconstructs and verifies lib/{compile,runtime,provided,test} from dependencies.lock.tsv.
.PARAMETER VerifyOnly
    If set, does not download missing JARs; fails if any JAR is missing or has a hash mismatch.
#>
param(
    [switch]$VerifyOnly
)

$ErrorActionPreference = "Stop"
$rootDir = Split-Path -Parent $PSScriptRoot
$manifestPath = Join-Path $rootDir "dependencies.lock.tsv"

if (-not (Test-Path $manifestPath)) {
    Write-Error "Manifest not found: $manifestPath"
    exit 1
}

$entries = Import-Csv -Path $manifestPath -Delimiter "`t"
$verifiedCount = 0

foreach ($entry in $entries) {
    $scopeDir = Join-Path $rootDir ("lib\" + $entry.scope)
    if (-not (Test-Path $scopeDir)) {
        if ($VerifyOnly) {
            Write-Error "Missing scope directory: $scopeDir"
            exit 1
        }
        New-Item -ItemType Directory -Path $scopeDir -Force | Out-Null
    }

    $jarName = "$($entry.artifactId)-$($entry.version).jar"
    $jarPath = Join-Path $scopeDir $jarName

    if (-not (Test-Path $jarPath)) {
        if ($VerifyOnly) {
            Write-Error "Missing dependency: $jarPath"
            exit 1
        }
        Write-Host "Downloading [$($entry.scope)] $jarName ..."
        Invoke-WebRequest -Uri $entry.url -OutFile $jarPath -UseBasicParsing
    }

    $actualSha1 = (Get-FileHash -Path $jarPath -Algorithm SHA1).Hash.ToLower()
    if ($actualSha1 -ne $entry.published_sha1.ToLower()) {
        Write-Error "SHA-1 mismatch for $jarName! Expected $($entry.published_sha1), got $actualSha1"
        exit 1
    }

    $actualSha256 = (Get-FileHash -Path $jarPath -Algorithm SHA256).Hash.ToLower()
    if ($actualSha256 -ne $entry.sha256.ToLower()) {
        Write-Error "SHA-256 mismatch for $jarName! Expected $($entry.sha256), got $actualSha256"
        exit 1
    }

    $verifiedCount++
}

Write-Host "Verified $verifiedCount dependencies against dependencies.lock.tsv (SHA-1 & SHA-256 OK)."
exit 0
