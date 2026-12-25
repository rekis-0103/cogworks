param(
    [string]$Memory = "2G",
    [switch]$SkipBuild,
    [switch]$ResetWorld
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$serverDir = Join-Path $root "test-server"

if ($ResetWorld -or !(Test-Path (Join-Path $serverDir "paper.jar"))) {
    & (Join-Path $PSScriptRoot "setup-test-server.ps1") -ResetWorld:$ResetWorld
}

if (!$SkipBuild) {
    Write-Host "Building Cogworks plugin & resource pack..." -ForegroundColor Cyan
    Push-Location $root
    try {
        & .\gradlew.bat deployTestServer --no-daemon
        if ($LASTEXITCODE -ne 0) { throw "Gradle build failed!" }
    } finally {
        Pop-Location
    }
}

Write-Host "Starting local PaperMC test server in $serverDir..." -ForegroundColor Green
Push-Location $serverDir
try {
    & java "-Xms$Memory" "-Xmx$Memory" -jar paper.jar --nogui
} finally {
    Pop-Location
}
