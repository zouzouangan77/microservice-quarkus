param(
    [switch]$DryRun
)

$ErrorActionPreference = 'Stop'

$servicePorts = [ordered]@{
    'api-gateway'     = 8080
    'auth-service'    = 8081
    'user-service'    = 8082
    'order-service'   = 8083
    'product-service' = 8084
}

foreach ($entry in $servicePorts.GetEnumerator()) {
    $name = $entry.Key
    $port = $entry.Value

    $connections = Get-NetTCPConnection -State Listen -ErrorAction SilentlyContinue |
        Where-Object { $_.LocalPort -eq $port }

    if (-not $connections) {
        Write-Output "Not running: $name (port $port)"
        continue
    }

    $pids = $connections | Select-Object -ExpandProperty OwningProcess -Unique

    foreach ($processId in $pids) {
        try {
            $process = Get-Process -Id $processId -ErrorAction Stop
            if ($DryRun) {
                Write-Output "[DryRun] Would stop: $name on port $port (PID $processId, $($process.ProcessName))"
            } else {
                Stop-Process -Id $processId -Force -ErrorAction Stop
                Write-Output "Stopped: $name on port $port (PID $processId, $($process.ProcessName))"
            }
        } catch {
            Write-Warning "Unable to stop $name on port $port (PID $processId): $($_.Exception.Message)"
        }
    }
}

if ($DryRun) {
    Write-Output 'Dry run complete. No process was terminated.'
} else {
    Write-Output 'Stop sequence complete.'
}
