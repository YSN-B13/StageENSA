#Requires -Version 7
[CmdletBinding()]
param(
    [Parameter(Mandatory)][ValidatePattern('^http://127\.0\.0\.1:[0-9]+(?:/stageensa)?$')][string]$InstanceA,
    [Parameter(Mandatory)][ValidatePattern('^http://127\.0\.0\.1:[0-9]+(?:/stageensa)?$')][string]$InstanceB,
    [Parameter(Mandatory)][PSCredential]$Coordinator,
    [Parameter(Mandatory)][ValidateRange(1,[long]::MaxValue)][long]$FiliereId,
    [Parameter(Mandatory)][ValidateRange(1,[long]::MaxValue)][long]$AcademicYearId
)

$ErrorActionPreference = 'Stop'
if ($InstanceA -eq $InstanceB) { throw 'Deux instances distinctes sont requises.' }

function Post($server,$path,$session,$data=$null) {
    $csrf = Invoke-RestMethod "$server/api/v1/auth/csrf" -WebSession $session -TimeoutSec 10
    $headers = @{}
    $headers[$csrf.headerName] = $csrf.token
    $args = @{ Uri="$server/api/v1/$path"; Method='POST'; WebSession=$session; Headers=$headers; TimeoutSec=15 }
    if ($null -ne $data) {
        $args.ContentType = 'application/json; charset=utf-8'
        $args.Body = $data | ConvertTo-Json -Depth 5 -Compress
    }
    Invoke-RestMethod @args
}

function SignIn($server,$email,$password) {
    $session = [Microsoft.PowerShell.Commands.WebRequestSession]::new()
    Post $server 'auth/login' $session @{ email=$email; password=$password } | Out-Null
    $session
}

function ExpectStatus([int]$status,[scriptblock]$operation) {
    try { & $operation | Out-Null }
    catch {
        if ($_.Exception.Response.StatusCode.value__ -eq $status) { return }
        throw
    }
    throw "La requête devait produire HTTP $status."
}

$token = [Guid]::NewGuid().ToString('N').Substring(0,12)
$email = "recette-rg5-$token@example.test"
$password = 'RcTest!' + [Convert]::ToHexString([Security.Cryptography.RandomNumberGenerator]::GetBytes(12))
$registration = Post $InstanceA 'auth/register/student' ([Microsoft.PowerShell.Commands.WebRequestSession]::new()) @{
    email=$email; password=$password; nom='Session'; prenom='Recette'
    numeroEtudiant="RG5-$token"; filiereId=$FiliereId; anneeUniversitaireId=$AcademicYearId; anneeEtude=5
}
$admin = SignIn $InstanceA $Coordinator.UserName $Coordinator.GetNetworkCredential().Password
$a = SignIn $InstanceA $email $password
$b = SignIn $InstanceB $email $password
$bDormant = SignIn $InstanceB $email $password
$tokenB = Invoke-RestMethod "$InstanceB/api/v1/auth/csrf" -WebSession $b -TimeoutSec 10
$headersB = @{}
$headersB[$tokenB.headerName] = $tokenB.token

$endpoint = "accounts/$($registration.id)"
Post $InstanceA "$endpoint/deactivate" $admin | Out-Null
try {
    ExpectStatus 401 { SignIn $InstanceA $email $password }
    ExpectStatus 401 { SignIn $InstanceB $email $password }
    ExpectStatus 401 { Invoke-RestMethod "$InstanceA/api/v1/auth/me" -WebSession $a }
    ExpectStatus 401 { Invoke-RestMethod "$InstanceB/api/v1/notifications/0/read" -Method POST -WebSession $b -Headers $headersB }
    Post $InstanceA "$endpoint/activate" $admin | Out-Null
    ExpectStatus 401 { Invoke-RestMethod "$InstanceB/api/v1/auth/me" -WebSession $bDormant }
    SignIn $InstanceB $email $password | Out-Null
    'RG5 PASS, deux connexions refusées, sessions révoquées et nouvelle connexion après réactivation.'
} finally {
    Post $InstanceA "$endpoint/deactivate" $admin | Out-Null
}
