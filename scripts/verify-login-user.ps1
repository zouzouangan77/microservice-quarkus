$ErrorActionPreference = 'Stop'

$email = 'qa.user@scalecore.local'
$password = 'QaUser123!'
$name = 'QA User'

$registerBody = @{ email = $email; password = $password; name = $name } | ConvertTo-Json
$loginBody = @{ email = $email; password = $password } | ConvertTo-Json

try {
    $registerResp = Invoke-WebRequest -Uri 'http://localhost:8081/auth/register' -Method Post -ContentType 'application/json' -Body $registerBody -UseBasicParsing -TimeoutSec 10
    Write-Output ("registerStatus=" + $registerResp.StatusCode)
} catch {
    if ($_.Exception.Response) {
        Write-Output ("registerStatus=" + [int]$_.Exception.Response.StatusCode)
    } else {
        Write-Output 'registerStatus=000'
    }
}

try {
    $loginResp = Invoke-RestMethod -Uri 'http://localhost:8081/auth/login' -Method Post -ContentType 'application/json' -Body $loginBody -TimeoutSec 10
    Write-Output 'authLoginStatus=200'
    Write-Output ("authRole=" + $loginResp.role)
    Write-Output ("tokenType=" + $loginResp.tokenType)
} catch {
    if ($_.Exception.Response) {
        Write-Output ("authLoginStatus=" + [int]$_.Exception.Response.StatusCode)
    } else {
        Write-Output 'authLoginStatus=000'
    }
}

try {
    $gatewayResp = Invoke-WebRequest -Uri 'http://localhost:8080/gateway/auth/token' -Method Post -ContentType 'application/json' -Body $loginBody -UseBasicParsing -TimeoutSec 10
    Write-Output ("gatewayLoginStatus=" + $gatewayResp.StatusCode)
} catch {
    if ($_.Exception.Response) {
        Write-Output ("gatewayLoginStatus=" + [int]$_.Exception.Response.StatusCode)
    } else {
        Write-Output 'gatewayLoginStatus=000'
    }
}

Write-Output ("credentials=email:" + $email + " password:" + $password)
