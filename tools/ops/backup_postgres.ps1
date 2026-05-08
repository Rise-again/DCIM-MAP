param(
    [string]$ContainerName = "liujimap-postgres",
    [string]$Database = "liujimap",
    [string]$User = "liujimap",
    [string]$OutputDir = "backups"
)

$ErrorActionPreference = "Stop"

New-Item -ItemType Directory -Force -Path $OutputDir | Out-Null
$timestamp = Get-Date -Format "yyyyMMdd-HHmmss"
$outputFile = Join-Path $OutputDir "postgres-$Database-$timestamp.sql.gz"

$tempSql = Join-Path $env:TEMP "liujimap-postgres-$timestamp.sql"
$tempError = Join-Path $env:TEMP "liujimap-postgres-$timestamp.err"
$dump = Start-Process `
    -FilePath "docker" `
    -ArgumentList @("exec", $ContainerName, "pg_dump", "-U", $User, "-d", $Database, "--clean", "--if-exists", "--no-owner", "--no-privileges") `
    -NoNewWindow `
    -Wait `
    -PassThru `
    -RedirectStandardOutput $tempSql `
    -RedirectStandardError $tempError

if ($dump.ExitCode -ne 0) {
    $message = Get-Content $tempError -Raw
    Remove-Item $tempSql, $tempError -Force -ErrorAction SilentlyContinue
    throw "pg_dump failed: $message"
}

$inputStream = [System.IO.File]::OpenRead($tempSql)
$outputStream = [System.IO.File]::Create($outputFile)
$gzipStream = New-Object System.IO.Compression.GzipStream($outputStream, [System.IO.Compression.CompressionMode]::Compress)
$inputStream.CopyTo($gzipStream)
$gzipStream.Dispose()
$outputStream.Dispose()
$inputStream.Dispose()
Remove-Item $tempSql, $tempError -Force -ErrorAction SilentlyContinue

Write-Host "Backup created: $outputFile"
