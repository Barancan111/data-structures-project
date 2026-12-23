# Compiles all main and test sources into out\classes using the bundled algs4.jar.
# Usage:  powershell -ExecutionPolicy Bypass -File scripts\build.ps1
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

$files = Get-ChildItem src, test -Recurse -Filter *.java | ForEach-Object { $_.FullName }
New-Item -ItemType Directory -Force -Path 'out\classes' | Out-Null

& javac -encoding UTF-8 -Xlint:all -cp 'lib\algs4.jar' -d 'out\classes' $files
if ($LASTEXITCODE -ne 0) {
    throw "Compilation failed (javac exit code $LASTEXITCODE)."
}
Write-Host "Compiled $($files.Count) Java source files -> out\classes"
