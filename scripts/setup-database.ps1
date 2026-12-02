param(
    [switch]$FreshInstall,
    [string]$MysqlExe = "C:\xampp\mysql\bin\mysql.exe",
    [string]$DbHost = "localhost",
    [int]$DbPort = 3306,
    [string]$DbUser = "root",
    [string]$DbPassword = ""
)

$ErrorActionPreference = "Stop"
$RepoRoot = Split-Path -Parent $PSScriptRoot
if (-not (Test-Path $MysqlExe)) {
    throw "Không tìm thấy mysql client tại: $MysqlExe"
}

$CommonArgs = @("-h", $DbHost, "-P", $DbPort, "-u", $DbUser, "--default-character-set=utf8mb4")
if ($DbPassword -ne "") {
    $CommonArgs += "-p$DbPassword"
}

if ($FreshInstall) {
    Write-Host "[1/4] Khởi tạo database hospital_drug_mining..."
    Get-Content (Join-Path $RepoRoot "database\database.sql") -Raw | & $MysqlExe @CommonArgs
    Write-Host "[2/4] Tạo schema (32 bảng)..."
    Get-Content (Join-Path $RepoRoot "database\schema.sql") -Raw | & $MysqlExe @CommonArgs
    Write-Host "[3/4] Tạo indexes..."
    Get-Content (Join-Path $RepoRoot "database\indexes.sql") -Raw | & $MysqlExe @CommonArgs
    Write-Host "[4/4] Nạp seed_demo.sql..."
    Get-Content (Join-Path $RepoRoot "database\seed_demo.sql") -Raw | & $MysqlExe @CommonArgs
} else {
    Write-Host "[1/2] Áp dụng migration an toàn v2 (không xóa dữ liệu cũ)..."
    Get-Content (Join-Path $RepoRoot "database\migration_v2_versioning.sql") -Raw | & $MysqlExe @CommonArgs
    Write-Host "[2/2] Đồng bộ seed dữ liệu tham khảo..."
    Get-Content (Join-Path $RepoRoot "database\seed_demo.sql") -Raw | & $MysqlExe @CommonArgs
}

Write-Host "Hoàn tất thiết lập MariaDB thành công." -ForegroundColor Green
