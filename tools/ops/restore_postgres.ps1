param(
    [Parameter(Mandatory = $true)]
    [string]$BackupFile,
    [string]$ContainerName = "liujimap-postgres",
    [string]$Database = "liujimap",
    [string]$User = "liujimap"
)

$ErrorActionPreference = "Stop"

if (!(Test-Path $BackupFile)) {
    throw "Backup file not found: $BackupFile"
}

$inputStream = [System.IO.File]::OpenRead($BackupFile)
$gzipStream = New-Object System.IO.Compression.GzipStream($inputStream, [System.IO.Compression.CompressionMode]::Decompress)
$reader = New-Object System.IO.StreamReader($gzipStream)
$sql = $reader.ReadToEnd()
$reader.Dispose()
$gzipStream.Dispose()
$inputStream.Dispose()

$sql | docker exec -i $ContainerName psql -U $User -d $Database

Write-Host "Restore completed from: $BackupFile"
