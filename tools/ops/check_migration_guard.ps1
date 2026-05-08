$ErrorActionPreference = "Stop"

$migrationDir = Join-Path $PSScriptRoot "..\\..\\backend\\src\\main\\resources\\db\\migration"
$files = Get-ChildItem -Path $migrationDir -Filter "*.sql" | Sort-Object Name
$dangerPatterns = @(
    "drop\s+column",
    "alter\s+column\s+.+\s+type",
    "drop\s+table",
    "truncate\s+table"
)

$violations = @()

foreach ($file in $files) {
    $content = Get-Content $file.FullName -Raw
    foreach ($pattern in $dangerPatterns) {
        if ($content -match $pattern) {
            $violations += [PSCustomObject]@{
                File = $file.Name
                Pattern = $pattern
            }
        }
    }
}

if ($violations.Count -gt 0) {
    Write-Error "High-risk migration statements detected. Take a backup first and use additive or multi-step migrations."
    $violations | Format-Table -AutoSize
    exit 1
}

Write-Host "Migration guard passed. No high-risk destructive statements detected."
