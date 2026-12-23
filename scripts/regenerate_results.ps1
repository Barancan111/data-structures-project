# Rebuilds the project and regenerates every file in data\ and results\ that is produced by
# the programs:
#   data\patients.csv               (200 simulated patients, seed 2026)
#   results\generator_output.txt
#   results\test_output.txt
#   results\benchmark_output.txt
#   results\benchmark_results.csv
#   results\chart_*.svg
#   results\console_demo.txt
#   results\policy_comparison_200.txt
#   results\error_handling_demo.txt
#
# Usage:  powershell -ExecutionPolicy Bypass -File scripts\regenerate_results.ps1
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root
& "$PSScriptRoot\build.ps1"

$cp = 'out\classes;lib\algs4.jar'
$java = "java `"-Dstdout.encoding=UTF-8`" `"-Dstderr.encoding=UTF-8`" -cp `"$cp`""

function Invoke-Cmd([string]$command, [string]$description) {
    & $env:ComSpec /c $command
    if ($LASTEXITCODE -ne 0) { throw "$description failed (exit code $LASTEXITCODE)." }
    Write-Host "[OK] $description"
}

Invoke-Cmd "$java hospital.io.PatientDatasetGenerator 200 data\patients.csv 2026 > results\generator_output.txt 2>&1" 'Generator -> data\patients.csv'
Invoke-Cmd "$java hospital.test.HospitalSystemTest > results\test_output.txt 2>&1" 'Test suite -> results\test_output.txt'
Invoke-Cmd "$java hospital.benchmark.PerformanceBenchmark > results\benchmark_output.txt 2>&1" 'Benchmark -> results\benchmark_output.txt + benchmark_results.csv'
Invoke-Cmd "$java hospital.benchmark.BenchmarkChartGenerator > nul 2>&1" 'Charts -> results\chart_*.svg'
Invoke-Cmd "$java hospital.app.Main < scripts\demo_input.txt > results\console_demo.txt 2>&1" 'Interactive demo -> results\console_demo.txt'
Invoke-Cmd "$java hospital.app.Main < scripts\comparison_input.txt > results\policy_comparison_200.txt 2>&1" 'Policy comparison -> results\policy_comparison_200.txt'
Invoke-Cmd "$java hospital.app.Main < scripts\error_handling_input.txt > results\error_handling_demo.txt 2>&1" 'Error handling demo -> results\error_handling_demo.txt'
Write-Host 'All results regenerated.'
