# Compiles the project and starts the interactive console application.
# Usage:  powershell -ExecutionPolicy Bypass -File scripts\run_app.ps1
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root
& "$PSScriptRoot\build.ps1"

& java '-Dstdout.encoding=UTF-8' '-Dstderr.encoding=UTF-8' -cp 'out\classes;lib\algs4.jar' hospital.app.Main
exit $LASTEXITCODE
