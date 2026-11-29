# Shopping Mall Parking Lot Management System — PowerShell Build Script
# Run from the project root: .\build.ps1
# Requires: JDK 17+ and Maven 3.8+ (or run .\build.ps1 -UseBundledMaven to use the local maven copy)

param(
    [switch]$Clean,
    [switch]$Deploy,
    [string]$TomcatHome = "$env:USERPROFILE\tomcat"
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

$ProjectDir   = $PSScriptRoot
$MavenBin     = "$env:USERPROFILE\maven\bin\mvn.cmd"
$JavaHome     = "C:\Program Files\Eclipse Adoptium\jdk-25.0.4.101-hotspot"
$WarFile      = "$ProjectDir\target\mall-parking.war"

# ── Resolve mvn ──────────────────────────────────────────────────────────────
$mvn = Get-Command mvn -ErrorAction SilentlyContinue
if (-not $mvn) {
    if (Test-Path $MavenBin) {
        $env:PATH = "$env:USERPROFILE\maven\bin;$env:PATH"
        $mvn = $MavenBin
    } else {
        Write-Error "Maven not found. Add Maven to PATH or place it at $env:USERPROFILE\maven."
        exit 1
    }
} else {
    $mvn = $mvn.Source
}

$env:JAVA_HOME = $JavaHome
Write-Host "Using Maven : $mvn" -ForegroundColor Cyan
Write-Host "Using Java  : $JavaHome" -ForegroundColor Cyan
Write-Host "Project root: $ProjectDir`n" -ForegroundColor Cyan

# ── Build ─────────────────────────────────────────────────────────────────────
Write-Host "Running: mvn clean package" -ForegroundColor Yellow
Set-Location $ProjectDir
& $mvn clean package
if ($LASTEXITCODE -ne 0) {
    Write-Error "BUILD FAILED (exit code $LASTEXITCODE)."
    exit $LASTEXITCODE
}

if (Test-Path $WarFile) {
    $size = [math]::Round((Get-Item $WarFile).Length / 1KB, 1)
    Write-Host "`n✅  BUILD SUCCESS — mall-parking.war ($size KB)" -ForegroundColor Green
} else {
    Write-Error "WAR file was not produced: $WarFile"
    exit 1
}

# ── Optional deploy ───────────────────────────────────────────────────────────
if ($Deploy) {
    $webapps = "$TomcatHome\webapps"
    if (-not (Test-Path $webapps)) {
        Write-Error "Tomcat webapps directory not found at $webapps. Set -TomcatHome correctly."
        exit 1
    }
    Write-Host "`nDeploying WAR to $webapps ..." -ForegroundColor Yellow
    Copy-Item -Path $WarFile -Destination "$webapps\mall-parking.war" -Force
    Write-Host "✅  Deployed. Start Tomcat and open http://localhost:8080/mall-parking/" -ForegroundColor Green
}
