# Compiles the project, runs the performance benchmark and regenerates the SVG charts.
# Usage:  powershell -ExecutionPolicy Bypass -File scripts\run_benchmark.ps1
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root
& "$PSScriptRoot\build.ps1"

& java '-Dstdout.encoding=UTF-8' '-Dstderr.encoding=UTF-8' -cp 'out\classes;lib\algs4.jar' hospital.benchmark.PerformanceBenchmark
if ($LASTEXITCODE -ne 0) { throw "Benchmark failed (exit code $LASTEXITCODE)." }

& java '-Dstdout.encoding=UTF-8' '-Dstderr.encoding=UTF-8' -cp 'out\classes;lib\algs4.jar' hospital.benchmark.BenchmarkChartGenerator
exit $LASTEXITCODE
