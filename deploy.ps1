# deploy.ps1 - deploy Lazy-Cent to remote server
param(
    [string]$LocalJar = "L:\git\ai\Lazy-Cent\target\LazyCent-0.0.1-SNAPSHOT.jar",
    [string]$Server   = "root@2.29.127.155",
    [string]$Service  = "lazy-cent",
    [string]$RemoteJar = "/opt/lazy-cent/app.jar",
    [string]$HealthUrl = "http://127.0.0.1:8080/actuator/health",
    [int]$HealthTimeoutSec = 30
)

$ErrorActionPreference = "Stop"

function Fail($msg) {
    Write-Host "ERROR: $msg" -ForegroundColor Red
    exit 1
}

# --- 0. Перевірка, що jar існує ---
if (-not (Test-Path $LocalJar)) {
    Fail "jar not found: $LocalJar"
}
$jarSize = (Get-Item $LocalJar).Length / 1MB
Write-Host ("Jar: {0} ({1:N1} MB)" -f $LocalJar, $jarSize)

# --- 1. Зупинка сервісу ---
Write-Host "[1/5] Stopping $Service..." -ForegroundColor Cyan
ssh $Server "systemctl stop $Service"
if ($LASTEXITCODE -ne 0) { Fail "failed to stop service" }

# --- 2. Бекап старого jar на сервері ---
Write-Host "[2/5] Backing up old jar..." -ForegroundColor Cyan
ssh $Server "cp -f $RemoteJar ${RemoteJar}.bak 2>/dev/null || true"

# --- 3. Копіювання нового jar ---
Write-Host "[3/5] Uploading jar..." -ForegroundColor Cyan
scp $LocalJar "${Server}:${RemoteJar}"
if ($LASTEXITCODE -ne 0) {
    Write-Host "ERROR: scp failed. Starting old jar..." -ForegroundColor Red
    ssh $Server "systemctl start $Service"
    Fail "deploy aborted"
}

# --- 4. Запуск сервісу ---
Write-Host "[4/5] Starting $Service..." -ForegroundColor Cyan
ssh $Server "systemctl start $Service"
if ($LASTEXITCODE -ne 0) { Fail "failed to start service" }

# --- 5. Health-перевірка з очікуванням ---
Write-Host "[5/5] Waiting for health at $HealthUrl (up to $HealthTimeoutSec s)..." -ForegroundColor Cyan
$deadline = (Get-Date).AddSeconds($HealthTimeoutSec)
$healthy  = $false
while ((Get-Date) -lt $deadline) {
    Start-Sleep -Seconds 2
    $out = ssh $Server "curl -fsS $HealthUrl 2>/dev/null || true"
    if ($LASTEXITCODE -eq 0 -and $out -match '"status"\s*:\s*"UP"') {
        $healthy = $true
        break
    }
    Write-Host "  ...not ready yet" -ForegroundColor DarkGray
}

if ($healthy) {
    Write-Host "Health: UP" -ForegroundColor Green
    Write-Host "Deploy completed successfully." -ForegroundColor Green
    exit 0
}

# --- Якщо не піднявся - відкат ---
Write-Host "Health check failed after $HealthTimeoutSec s. Rolling back..." -ForegroundColor Yellow
ssh $Server "systemctl stop $Service; cp -f ${RemoteJar}.bak $RemoteJar; systemctl start $Service"
if ($LASTEXITCODE -ne 0) {
    Fail "rollback failed! service may be down, check manually"
}
Write-Host "Rolled back to previous jar. Check logs:" -ForegroundColor Yellow
Write-Host "  ssh $Server `"journalctl -u $Service -n 100 --no-pager`"" -ForegroundColor Yellow
exit 1