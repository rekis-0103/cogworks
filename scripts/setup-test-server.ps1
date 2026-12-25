param(
    [string]$PaperVersion = "26.3"
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$serverDir = Join-Path $root "test-server"
$pluginsDir = Join-Path $serverDir "plugins"

New-Item -ItemType Directory -Force -Path $pluginsDir | Out-Null

$paperJar = Join-Path $serverDir "paper.jar"
if (!(Test-Path $paperJar)) {
    Write-Host "Fetching latest STABLE PaperMC $PaperVersion build metadata..." -ForegroundColor Cyan
    $headers = @{ "User-Agent" = "GearhavenTestServerSetup/2.0" }
    $builds = Invoke-RestMethod "https://fill.papermc.io/v3/projects/paper/versions/$PaperVersion/builds" -Headers $headers
    $latest = $builds[0]
    $downloadUrl = $latest.downloads.'server:default'.url
    $buildId = $latest.id
    Write-Host "Downloading Paper $PaperVersion build #$buildId ($($latest.channel))..." -ForegroundColor Cyan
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
$templateProps = Join-Path $root "server-config\server.properties.template"
if (!(Test-Path $propsPath) -and (Test-Path $templateProps)) {
    Copy-Item -Path $templateProps -Destination $propsPath
}

Write-Host "Test server directory ready at $serverDir (Paper $PaperVersion)" -ForegroundColor Green
