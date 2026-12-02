param(
    [string]$MavenRepo = "D:\.m2\repository",
    [string]$TempDir = "D:\temp"
)

$ErrorActionPreference = "Stop"
$RepoRoot = Split-Path -Parent $PSScriptRoot
Set-Location $RepoRoot

if (Test-Path $TempDir) {
    $env:TEMP = $TempDir
    $env:TMP = $TempDir
}

Write-Host "[1/2] Build package..."
.\mvnw.cmd "-Dmaven.repo.local=$MavenRepo" "-DskipTests" package
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

$JarPath = Join-Path $RepoRoot "target\hospital-drug-mining-1.0.0.jar"
$JavaTmp = if (Test-Path $TempDir) { $TempDir } else { $env:TEMP }

Write-Host "[2/2] Chạy thực nghiệm RealExperimentRunner trên dữ liệu MIMIC-III Demo..." -ForegroundColor Cyan
java "-Dfile.encoding=UTF-8" "-Djava.io.tmpdir=$JavaTmp" "-Dspring.profiles.active=experiment" -jar $JarPath
exit $LASTEXITCODE
