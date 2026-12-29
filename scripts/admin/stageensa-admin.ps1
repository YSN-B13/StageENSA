#Requires -Version 7
param(
    [Parameter(Mandatory)][string]$Jar,
    [Parameter(Mandatory, ValueFromRemainingArguments)][string[]]$Command
)
$ErrorActionPreference = 'Stop'
$jarPath = (Resolve-Path -LiteralPath $Jar).Path
$workspace = (Resolve-Path "$PSScriptRoot/../..").Path
$hash = (Get-FileHash -LiteralPath $jarPath).Hash
$libraries = Join-Path $workspace "private/admin-libs/$hash"
$null = New-Item -Force -ItemType Directory -Path $libraries
$zip = [IO.Compression.ZipFile]::OpenRead($jarPath)
try {
    foreach ($pattern in 'mysql-connector-j-', 'spring-security-crypto-', 'spring-jcl-') {
        $items = @($zip.Entries | Where-Object { $_.FullName -match "^BOOT-INF/lib/$pattern[^/]+\.jar$" })
        if ($items.Count -ne 1) { throw "Bibliothèque absente du JAR : $pattern" }
        $destination = Join-Path $libraries $items[0].Name
        [IO.Compression.ZipFileExtensions]::ExtractToFile($items[0], $destination, $true)
    }
} finally {
    $zip.Dispose()
}
& java '-Dfile.encoding=UTF-8' -cp "$libraries/*" "$PSScriptRoot/StageEnsaAdmin.java" @Command
exit $LASTEXITCODE
