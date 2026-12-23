$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$dir = Join-Path $root 'docs\diagrams'

$items = @(
    @{ Src = 'class_diagram.mmd';    Out = 'class_diagram.png';    Width = 1600 },
    @{ Src = 'state_diagram.mmd';    Out = 'state_diagram.png';    Width = 820  },
    @{ Src = 'sequence_diagram.mmd'; Out = 'sequence_diagram.png'; Width = 1250 }
)

foreach ($item in $items) {
    $sourcePath = Join-Path $dir $item.Src
    $outputPath = Join-Path $dir $item.Out
    $text = [System.IO.File]::ReadAllText($sourcePath)
    $base64 = [Convert]::ToBase64String([System.Text.Encoding]::UTF8.GetBytes($text)).TrimEnd('=').Replace('+', '-').Replace('/', '_')
    $url = "https://mermaid.ink/img/${base64}?type=png&bgColor=FFFFFF&width=$($item.Width)"

    $ok = $false
    for ($attempt = 1; $attempt -le 4 -and -not $ok; $attempt++) {
        try {
            $response = Invoke-WebRequest -Uri $url -UseBasicParsing -TimeoutSec 90
            [System.IO.File]::WriteAllBytes($outputPath, $response.Content)
            $ok = $true
        } catch {
            Write-Host "Attempt $attempt failed for $($item.Src): $($_.Exception.Message)"
            Start-Sleep -Seconds 3
        }
    }
    if (-not $ok) {
        throw "Could not render $($item.Src) - check the internet connection or the Mermaid syntax."
    }
    Write-Host "[OK] $($item.Src) -> $($item.Out) ($($response.Content.Length) bytes)"
}
