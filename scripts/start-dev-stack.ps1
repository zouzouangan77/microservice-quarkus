$ErrorActionPreference = 'Stop'

Set-Location (Split-Path -Parent $PSScriptRoot)

docker compose --profile services --profile tools up -d
if ($LASTEXITCODE -ne 0) {
    throw "docker compose up failed with exit code $LASTEXITCODE"
}

Write-Output "Dev stack started: infra + services + kafka-ui"
Write-Output "Gateway: http://localhost:8080"
Write-Output "Kafka UI: http://localhost:8090"
