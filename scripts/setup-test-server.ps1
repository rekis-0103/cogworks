param(
    [string]$PaperVersion = "26.3",
    [switch]$SkipVia,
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

if (!$SkipVia) {
    $viaPlugins = @(
        @{ Slug = "viaversion"; Prefix = "ViaVersion" },
        @{ Slug = "viabackwards"; Prefix = "ViaBackwards" }
    )
    foreach ($vp in $viaPlugins) {
        $existing = Get-ChildItem -Path $pluginsDir -Filter "$($vp.Prefix)*.jar" -ErrorAction SilentlyContinue
        if ($existing) {
            Write-Host "$($vp.Prefix) already exists: $($existing[0].Name)" -ForegroundColor Yellow
            continue
        }
        Write-Host "Fetching latest $($vp.Prefix) for Paper from Modrinth..." -ForegroundColor Cyan
        $vers = Invoke-RestMethod "https://api.modrinth.com/v2/project/$($vp.Slug)/version?loaders=%5B%22paper%22%5D" -Headers $headers
        $latestVer = $vers[0]
        $file = $latestVer.files | Where-Object { $_.primary } | Select-Object -First 1
        $dest = Join-Path $pluginsDir $file.filename
        Write-Host "Downloading $($file.filename) ($($latestVer.version_number))..." -ForegroundColor Cyan
        curl.exe -sSL -o $dest $file.url
        Write-Host "Downloaded $dest" -ForegroundColor Green
    }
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

Write-Host "Test server directory ready at $serverDir (Paper $PaperVersion + multi-version ViaVersion/ViaBackwards)" -ForegroundColor Green
