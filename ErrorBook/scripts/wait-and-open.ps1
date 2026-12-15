# Waits until ErrorBook answers, then opens the default browser.
param([int]$Port = 8080)
$url = "http://127.0.0.1:$Port/api/health"
for ($i = 0; $i -lt 180; $i++) {
    try {
        $r = Invoke-WebRequest -Uri $url -UseBasicParsing -TimeoutSec 2
        if ($r.StatusCode -eq 200) {
            Write-Host ""
            Write-Host "[OK] ErrorBook is ready: http://localhost:$Port  (opening your browser)" -ForegroundColor Green
            Write-Host "     Keep this window open while you use the app. Press Ctrl+C to stop."
            Start-Process "http://localhost:$Port"
            exit 0
        }
    } catch { }
    Start-Sleep -Seconds 1
}
Write-Host "[WARN] ErrorBook did not answer within 3 minutes. Look for errors above." -ForegroundColor Yellow
