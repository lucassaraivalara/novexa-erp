param(
    [Parameter(Mandatory)]
    [ValidateSet("start", "stop", "status")]
    [string]$Action,

    [Parameter(Mandatory)]
    [ValidateSet("integration", "codex", "argon", "copilot")]
    [string]$Agent
)

$rootByAgent = @{
    integration = "C:\Users\lucas\IdeaProjects\novexa-erp-ux-evolution\integration"
    codex = "C:\Users\lucas\IdeaProjects\novexa-erp-ux-evolution\codex"
    argon = "C:\Users\lucas\IdeaProjects\novexa-erp-ux-evolution\argon"
    copilot = "C:\Users\lucas\IdeaProjects\novexa-erp-ux-evolution\copilot"
}
$databaseByAgent = @{
    integration = "novexa_ux_evolution_v82"
    codex = "novexa_ux_codex_v82"
    argon = "novexa_ux_argon_v82"
    copilot = "novexa_ux_copilot_v82"
}
$backendPortByAgent = @{
    integration = 8080
    codex = 8081
    argon = 8082
    copilot = 8083
}
$frontendPortByAgent = @{
    integration = 5173
    codex = 5174
    argon = 5175
    copilot = 5176
}

$root = $rootByAgent[$Agent]
$backendDir = Join-Path $root "backend\novexa-api"
$frontendDir = Join-Path $root "frontend"
$runtimeDir = Join-Path $env:LOCALAPPDATA "NovexaUX"
$backendPidFile = Join-Path $runtimeDir "$Agent-backend.pid"
$frontendPidFile = Join-Path $runtimeDir "$Agent-frontend.pid"

New-Item -ItemType Directory -Force -Path $runtimeDir | Out-Null

function Stop-PidFile {
    param([string]$PidFile)
    if (-not (Test-Path $PidFile)) { return }
    $pidValue = [int](Get-Content -Raw $PidFile)
    $queue = New-Object System.Collections.Generic.Queue[int]
    $queue.Enqueue($pidValue)
    $all = @()
    while ($queue.Count -gt 0) {
        $current = $queue.Dequeue()
        $all += $current
        Get-CimInstance Win32_Process -Filter "ParentProcessId=$current" -ErrorAction SilentlyContinue |
            ForEach-Object { $queue.Enqueue([int]$_.ProcessId) }
    }
    foreach ($processId in $all | Sort-Object -Descending) {
        if (Get-Process -Id $processId -ErrorAction SilentlyContinue) {
            Stop-Process -Id $processId -Force -ErrorAction SilentlyContinue
        }
    }
    Remove-Item -Force $PidFile
}

if ($Action -eq "stop") {
    Stop-PidFile $frontendPidFile
    Stop-PidFile $backendPidFile
    Write-Output "Stopped $Agent frontend and backend."
    exit 0
}

if ($Action -eq "status") {
    foreach ($kind in @("backend", "frontend")) {
        $pidFile = if ($kind -eq "backend") { $backendPidFile } else { $frontendPidFile }
        $running = $false
        if (Test-Path $pidFile) {
            $pidValue = [int](Get-Content -Raw $pidFile)
            $running = [bool](Get-Process -Id $pidValue -ErrorAction SilentlyContinue)
        }
        Write-Output "$Agent-$kind=$running"
    }
    exit 0
}

if ([string]::IsNullOrWhiteSpace($env:DB_PASSWORD)) {
    throw "DB_PASSWORD is required for local PostgreSQL access. It must not be stored in the repository."
}

$backendPort = $backendPortByAgent[$Agent]
$frontendPort = $frontendPortByAgent[$Agent]
$database = $databaseByAgent[$Agent]
$dummyOciConfig = Join-Path $runtimeDir "$Agent-oci-config-not-used"
$imageDirectory = Join-Path $runtimeDir "storage\$Agent"
$frontendOrigin = "http://127.0.0.1:$frontendPort"

foreach ($port in @($backendPort, $frontendPort)) {
    $listeners = @(Get-NetTCPConnection -State Listen -LocalPort $port -ErrorAction SilentlyContinue)
    if ($listeners.Count -gt 0) {
        throw "Port $port is already in use; refusing to bind another environment to it."
    }
}

$rng = [Security.Cryptography.RandomNumberGenerator]::Create()
$jwtBytes = New-Object byte[] 48
$rng.GetBytes($jwtBytes)
$rng.Dispose()
$jwtSecret = [Convert]::ToBase64String($jwtBytes)

$backendRunner = Join-Path $runtimeDir "$Agent-backend.ps1"
@(
    "Set-Location '$backendDir'"
    "`$env:SPRING_PROFILES_ACTIVE='local'"
    "`$env:SPRING_DATASOURCE_URL='jdbc:postgresql://localhost:5432/$database'"
    "`$env:LOCAL_DB_USERNAME='postgres'"
    "`$env:LOCAL_DB_PASSWORD=[Environment]::GetEnvironmentVariable('DB_PASSWORD','Process')"
    "`$env:SERVER_PORT='$backendPort'"
    "`$env:LOCAL_JWT_SECRET='$jwtSecret'"
    "`$env:LOCAL_CORS_ALLOWED_ORIGINS='$frontendOrigin'"
    "`$env:LOCAL_API_PUBLIC_BASE_URL='http://127.0.0.1:$backendPort'"
    "`$env:LOCAL_IMAGE_STORAGE_DIR='$imageDirectory'"
    "`$env:OCI_CONFIG_FILE='$dummyOciConfig'"
    "`$env:OCI_REGION='us-ashburn-1'"
    "`$env:OCI_NAMESPACE='novexa-ux-local'"
    "`$env:OCI_BUCKET='novexa-ux-local-$Agent'"
    "`$env:SUPABASE_URL='http://127.0.0.1:9'"
    "`$env:SUPABASE_BUCKET='local'"
    ".\mvnw.cmd spring-boot:run"
) | Set-Content -Path $backendRunner -Encoding UTF8

$backendProcess = Start-Process -FilePath "powershell.exe" -ArgumentList @("-NoProfile", "-ExecutionPolicy", "Bypass", "-File", $backendRunner) -WorkingDirectory $backendDir -WindowStyle Hidden -PassThru
Set-Content -Path $backendPidFile -Value $backendProcess.Id -NoNewline

$frontendRunner = Join-Path $runtimeDir "$Agent-frontend.ps1"
@(
    "Set-Location '$frontendDir'"
    "`$env:VITE_API_URL='http://127.0.0.1:$backendPort'"
    "npx vite --host 127.0.0.1 --port $frontendPort --strictPort"
) | Set-Content -Path $frontendRunner -Encoding UTF8
$frontendProcess = Start-Process -FilePath "powershell.exe" -ArgumentList @("-NoProfile", "-ExecutionPolicy", "Bypass", "-File", $frontendRunner) -WorkingDirectory $frontendDir -WindowStyle Hidden -PassThru
Set-Content -Path $frontendPidFile -Value $frontendProcess.Id -NoNewline

Write-Output "Started $Agent backend on http://127.0.0.1:$backendPort"
Write-Output "Started $Agent frontend on http://127.0.0.1:$frontendPort"
Write-Output "Database: $database"
