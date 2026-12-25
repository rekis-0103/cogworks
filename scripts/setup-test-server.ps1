param(
    [string]$PaperVersion = "26.4.1"
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$serverDir = Join-Path $root "test-server"
$pluginsDir = Join-Path $serverDir "plugins"

New-Item -ItemType Directory -Force -Path $pluginsDir | Out-Null

$paperJar = Join-Path $serverDir "paper.jar"
if (!(Test-Path $paperJar)) {
    Write-Host "Fetching latest PaperMC $PaperVersion build metadata..." -ForegroundColor Cyan
    $headers = @{ "User-Agent" = "CogworksTestServerSetup/1.0" }
    $builds = Invoke-RestMethod "https://fill.papermc.io/v3/projects/paper/versions/$PaperVersion/builds" -Headers $headers
    $latest = $builds[0]
    $downloadUrl = $latest.downloads.'server:default'.url
    $buildId = $latest.id
    Write-Host "Downloading Paper $PaperVersion build #$buildId..." -ForegroundColor Cyan
    curl.exe -sSL -o $paperJar $downloadUrl
    Write-Host "Downloaded $paperJar" -ForegroundColor Green
} else {
    Write-Host "Paper jar already exists at $paperJar" -ForegroundColor Yellow
}

$eulaPath = Join-Path $serverDir "eula.txt"
if (!(Test-Path $eulaPath)) {
    Set-Content -Path $eulaPath -Value "eula=true" -Encoding ASCII
}

$propsPath = Join-Path $serverDir "server.properties"
if (!(Test-Path $propsPath)) {
    @"
motd=Cogworks Local Dev Server (Create Mod for Vanilla)
online-mode=false
gamemode=creative
difficulty=peaceful
level-type=minecraft\:flat
spawn-protection=0
allow-flight=true
max-players=10
view-distance=10
simulation-distance=8
"@ | Set-Content -Path $propsPath -Encoding ASCII
}

Write-Host "Test server directory ready at $serverDir" -ForegroundColor Green
