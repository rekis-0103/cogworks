$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot

Push-Location $root
try {
    Write-Host "Building reproducible cogworks-pack.zip + SHA-1..." -ForegroundColor Cyan
    & .\gradlew.bat :resource-pack:buildPack --no-daemon
    if ($LASTEXITCODE -ne 0) { throw "Resource pack build failed!" }

    $dist = Join-Path $root "resource-pack\build\distributions"
    $zip = Join-Path $dist "cogworks-pack.zip"
    $sha1 = (Get-Content (Join-Path $dist "cogworks-pack.sha1") -Raw).Trim()
    $size = (Get-Item $zip).Length

    Write-Host ""
    Write-Host "=== Resource Pack Ready for HTTPS Hosting ===" -ForegroundColor Green
    Write-Host "File  : $zip ($size bytes)"
    Write-Host "SHA-1 : $sha1"
    Write-Host ""
    Write-Host "Upload cogworks-pack.zip to your HTTPS host (GitHub Releases / Cloudflare R2 / Nginx),"
    Write-Host "then configure plugins/Cogworks/config.yml:"
    Write-Host "  resource-pack:"
    Write-Host "    url: `"https://your-host.example/cogworks-pack.zip`""
    Write-Host "    sha1: `"$sha1`""
    Write-Host "    dev-embedded-server:"
    Write-Host "      enabled: false"
} finally {
    Pop-Location
}
