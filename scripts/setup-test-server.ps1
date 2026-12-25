param(
    [string]$PaperVersion = "26.3",
    [switch]$ResetWorld
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$serverDir = Join-Path $root "test-server"
$pluginsDir = Join-Path $serverDir "plugins"
$headers = @{ "User-Agent" = "GearhavenTestServerSetup/2.0" }

New-Item -ItemType Directory -Force -Path $pluginsDir | Out-Null

# Detect Paper version mismatch (downgrading world data across MC versions corrupts chunks)
$versionMarker = Join-Path $serverDir ".paper-version"
$previousVersion = if (Test-Path $versionMarker) { (Get-Content $versionMarker -Raw).Trim() } else { "" }
$versionChanged = ($previousVersion -ne "") -and ($previousVersion -ne $PaperVersion)

if ($ResetWorld -or $versionChanged) {
    if ($versionChanged) {
        Write-Host "Paper version changed ($previousVersion -> $PaperVersion). Cleaning stale worlds/configs to prevent chunk downgrade errors..." -ForegroundColor Yellow
    } else {
        Write-Host "Resetting test-server worlds and Paper configs..." -ForegroundColor Yellow
    }
    foreach ($rel in @("world", "world_nether", "world_the_end", "config", "plugins\Cogworks\data")) {
        $target = Join-Path $serverDir $rel
        if (Test-Path $target) {
            Remove-Item -Recurse -Force $target
        }
    }
    if ($versionChanged -and (Test-Path (Join-Path $serverDir "paper.jar"))) {
        Remove-Item -Force (Join-Path $serverDir "paper.jar")
    }
}

$paperJar = Join-Path $serverDir "paper.jar"
if (!(Test-Path $paperJar)) {
    Write-Host "Fetching latest STABLE PaperMC $PaperVersion build metadata..." -ForegroundColor Cyan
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

Set-Content -Path $versionMarker -Value $PaperVersion -Encoding ASCII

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
