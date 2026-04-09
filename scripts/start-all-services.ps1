$ErrorActionPreference = 'Stop'

$root = Split-Path -Parent $PSScriptRoot

$services = @(
    'auth-service',
    'user-service',
    'order-service',
    'product-service',
    'api-gateway'
)

foreach ($service in $services) {
    $servicePath = Join-Path $root $service
    if (-not (Test-Path $servicePath)) {
        Write-Warning "Service path not found: $servicePath"
        continue
    }

    $cmd = "Set-Location '$servicePath'; cmd /c \"mvn quarkus:dev -Dquarkus.enforceBuildGoal=false\""
    Start-Process powershell -ArgumentList '-NoExit', '-Command', $cmd | Out-Null
    Write-Output "Started: $service"
}

Write-Output 'All launch commands sent. Check opened terminals for startup logs.'
