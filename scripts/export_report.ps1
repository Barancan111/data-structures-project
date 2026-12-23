# Exports docs\Technical_Report.md to a self-contained HTML file and a printable PDF.
#
# Requirements:
#   - Pandoc 3.x (https://pandoc.org/installing.html). The script looks for `pandoc` on PATH
#     or in the PANDOC environment variable, e.g.
#         $env:PANDOC = 'C:\tools\pandoc\pandoc.exe'
#   - Microsoft Edge or Google Chrome (used in headless mode to print the PDF).
#
# Usage:  powershell -ExecutionPolicy Bypass -File scripts\export_report.ps1
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

$pandoc = $env:PANDOC
if (-not $pandoc) {
    $cmd = Get-Command pandoc -ErrorAction SilentlyContinue
    if ($cmd) { $pandoc = $cmd.Source }
}
if (-not $pandoc -or -not (Test-Path $pandoc)) {
    throw 'Pandoc was not found. Install Pandoc 3.x and add it to PATH, or set $env:PANDOC to pandoc.exe.'
}

$md   = Join-Path $root 'docs\Technical_Report.md'
$css  = Join-Path $root 'docs\report.css'
$html = Join-Path $root 'docs\Technical_Report.html'
$pdf  = Join-Path $root 'docs\Technical_Report.pdf'

# gfm_auto_identifiers makes heading anchors match the GitHub-style links in the report's
# hand-written table of contents. --embed-resources inlines the CSS, PNG diagrams and SVG charts.
& $pandoc $md `
    --from 'markdown+gfm_auto_identifiers+pipe_tables+task_lists' `
    --to html5 `
    --standalone `
    --embed-resources `
    --css $css `
    --metadata pagetitle='Hospital Patient Priority Management System - Technical Report' `
    --resource-path docs `
    --output $html
if ($LASTEXITCODE -ne 0) { throw "Pandoc failed (exit code $LASTEXITCODE)." }
Write-Host "[OK] HTML written: docs\Technical_Report.html ($((Get-Item $html).Length) bytes)"

$browser = $null
foreach ($candidate in @(
    'C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe',
    'C:\Program Files\Microsoft\Edge\Application\msedge.exe',
    'C:\Program Files\Google\Chrome\Application\chrome.exe',
    'C:\Program Files (x86)\Google\Chrome\Application\chrome.exe')) {
    if (Test-Path $candidate) { $browser = $candidate; break }
}
if (-not $browser) {
    Write-Host '[SKIP] No Edge/Chrome found for PDF printing. Open docs\Technical_Report.html and print to PDF.'
    exit 0
}

if (Test-Path $pdf) { Remove-Item $pdf -Force }
$url = 'file:///' + ($html -replace '\\', '/')
$profileDir = Join-Path $env:TEMP ('report_pdf_profile_' + [Guid]::NewGuid().ToString('N'))
$stdoutLog = Join-Path $env:TEMP ('report_pdf_stdout_' + [Guid]::NewGuid().ToString('N') + '.txt')
$stderrLog = Join-Path $env:TEMP ('report_pdf_stderr_' + [Guid]::NewGuid().ToString('N') + '.txt')
# Quotes are embedded because the project path may contain spaces ("Varsayılan Proje").
$browserArgs = @(
    '--headless=new', '--disable-gpu', '--no-sandbox', '--no-pdf-header-footer', '--no-first-run',
    "--user-data-dir=`"$profileDir`"", '--virtual-time-budget=10000',
    "--print-to-pdf=`"$pdf`"", "`"$url`""
)
# Start-Process + redirected streams avoids Windows PowerShell turning headless-browser diagnostic
# messages on stderr into terminating errors.
$proc = Start-Process -FilePath $browser -ArgumentList $browserArgs -Wait -PassThru -WindowStyle Hidden `
    -RedirectStandardOutput $stdoutLog -RedirectStandardError $stderrLog
Remove-Item $stdoutLog, $stderrLog -Force -ErrorAction SilentlyContinue
if (-not (Test-Path $pdf) -or (Get-Item $pdf).Length -lt 10000) {
    throw "The browser did not produce the PDF file (exit code $($proc.ExitCode))."
}
Remove-Item $profileDir -Recurse -Force -ErrorAction SilentlyContinue
Write-Host "[OK] PDF written:  docs\Technical_Report.pdf ($((Get-Item $pdf).Length) bytes)"
