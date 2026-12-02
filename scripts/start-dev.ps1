param(
    [string]$Profile = "dev",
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

$JarPath = Join-Path $RepoRoot "target\hospital-drug-mining-1.0.0.jar"
if (-not (Test-Path $JarPath)) {
    Write-Host "Chưa thấy file JAR, tiến hành đóng gói..."
    .\mvnw.cmd "-Dmaven.repo.local=$MavenRepo" "-DskipTests" package
}

Write-Host "Khởi chạy HospitalDrugMining (profile=$Profile) tại http://localhost:8080 ..." -ForegroundColor Cyan
$JavaTmp = if (Test-Path $TempDir) { $TempDir } else { $env:TEMP }
java "-Dfile.encoding=UTF-8" "-Djava.io.tmpdir=$JavaTmp" "-Dspring.profiles.active=$Profile" -jar $JarPath
