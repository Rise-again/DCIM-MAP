param(
    [string]$SourcePath,
    [string]$PdfPath
)

$ErrorActionPreference = "Stop"

$outDir = Split-Path -Parent $PdfPath
New-Item -ItemType Directory -Force -Path $outDir | Out-Null

$word = New-Object -ComObject Word.Application
$word.Visible = $false
$word.DisplayAlerts = 0
$word.AutomationSecurity = 3

try {
    $doc = $word.Documents.OpenNoRepairDialog($SourcePath, $false, $true)
    $pages = $doc.ComputeStatistics(2)
    $doc.ExportAsFixedFormat($PdfPath, 17)
    $doc.Close($false)
    Write-Output "PDF=$PdfPath"
    Write-Output "PAGES=$pages"
} finally {
    $word.Quit()
}
