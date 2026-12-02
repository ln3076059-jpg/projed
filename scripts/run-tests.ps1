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

.\mvnw.cmd "-Dmaven.repo.local=$MavenRepo" test
exit $LASTEXITCODE
