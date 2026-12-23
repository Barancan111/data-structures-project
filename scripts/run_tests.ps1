# Compiles the project and runs the self-contained test suite (17 tests).
# Usage:  powershell -ExecutionPolicy Bypass -File scripts\run_tests.ps1
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root
& "$PSScriptRoot\build.ps1"

& java '-Dstdout.encoding=UTF-8' '-Dstderr.encoding=UTF-8' -cp 'out\classes;lib\algs4.jar' hospital.test.HospitalSystemTest
exit $LASTEXITCODE
