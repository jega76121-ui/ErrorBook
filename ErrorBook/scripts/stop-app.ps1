# Stops ErrorBook gracefully (stop signal file), and forces it only if it does not react.
param([int]$Port = 8080)
Set-Location (Split-Path -Parent $PSScriptRoot)

function Get-Listener {
    Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue | Select-Object -First 1
}

$conn = Get-Listener
if (-not $conn) {
    Write-Host "ErrorBook is not running (nothing is listening on port $Port)."
    Remove-Item 'data\stop.signal' -Force -ErrorAction SilentlyContinue
    exit 0
}

$procId = $conn.OwningProcess
$proc = Get-CimInstance Win32_Process -Filter "ProcessId = $procId" -ErrorAction SilentlyContinue
if ($proc -and $proc.CommandLine -and ($proc.CommandLine -notmatch 'errorbook')) {
    Write-Host "Port $Port is used by another program ($($proc.Name)), not by ErrorBook. Nothing was stopped." -ForegroundColor Yellow
    exit 1
}

New-Item -ItemType Directory -Force -Path 'data' | Out-Null
New-Item -ItemType File -Force -Path 'data\stop.signal' | Out-Null
Write-Host "Asking ErrorBook to shut down safely..."
for ($i = 0; $i -lt 20; $i++) {
    Start-Sleep -Seconds 1
    if (-not (Get-Listener)) {
        Write-Host "ErrorBook has stopped. Your data is saved in data\errorbook.db" -ForegroundColor Green
        exit 0
    }
}
Write-Host "ErrorBook did not react in 20 seconds - stopping the process (your data is safe, SQLite commits are atomic)." -ForegroundColor Yellow
Stop-Process -Id $procId -Force -ErrorAction SilentlyContinue
Remove-Item 'data\stop.signal' -Force -ErrorAction SilentlyContinue
Write-Host "ErrorBook has stopped."
