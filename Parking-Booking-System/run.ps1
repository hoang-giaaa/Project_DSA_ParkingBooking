param(
    [string]$ConnectorJar,
    [switch]$BuildOnly,
    [switch]$Test,
    [switch]$Demo,
    [switch]$Benchmark,
    [switch]$FullSort,
    [switch]$Customer
)

$ErrorActionPreference = 'Stop'
$sourceDir = Join-Path $PSScriptRoot 'backend/src'
$outputDir = Join-Path $PSScriptRoot 'bin'
$sources = @(Get-ChildItem -LiteralPath $sourceDir -Recurse -File -Filter '*.java' |
    ForEach-Object { $_.FullName })

if ($Test) {
    $sources += @(Get-ChildItem -LiteralPath (Join-Path $PSScriptRoot 'backend/tests') -Recurse -File -Filter '*.java' |
        ForEach-Object { $_.FullName })
}

if (-not ($BuildOnly -or $Test -or $Demo -or $Benchmark)) {
    if (-not $ConnectorJar) {
        $ConnectorJar = Join-Path $PSScriptRoot 'lib/mysql-connector-j-8.4.0.jar'
    }
    $ConnectorJar = (Resolve-Path -LiteralPath $ConnectorJar).Path
    if (-not (Test-Path -LiteralPath (Join-Path $PSScriptRoot 'db.properties') -PathType Leaf)) {
        throw 'Copy database/db.properties.example to db.properties and set your MySQL credentials.'
    }
}

$jdkBin = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin' }
$javac = if ($jdkBin) { Join-Path $jdkBin 'javac.exe' } else { 'javac' }
$java = if ($jdkBin) { Join-Path $jdkBin 'java.exe' } else { 'java' }

New-Item -Path $outputDir -ItemType Directory -Force | Out-Null
& $javac --release 17 -encoding UTF-8 -d $outputDir @sources
if ($LASTEXITCODE -ne 0) {
    exit $LASTEXITCODE
}

if ($Test) {
    & $java -cp $outputDir PhaseTwoTests
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
    & $java -cp $outputDir PhaseThreeTests
    exit $LASTEXITCODE
}

if ($Demo -and -not $BuildOnly) {
    & $java -cp $outputDir parkingbookingsystem.RouteDemoFrame
    exit $LASTEXITCODE
}

if ($Benchmark -and -not $BuildOnly) {
    $resultsDir = Join-Path $outputDir ('benchmark-' + [guid]::NewGuid().ToString('N'))
    New-Item -Path $resultsDir -ItemType Directory | Out-Null
    $generator = Join-Path $PSScriptRoot 'backend/benchmark/generate_benchmark_requests.py'
    $offPeak = Join-Path $resultsDir 'off-peak.csv'
    $peak = Join-Path $resultsDir 'peak.csv'
    $results = Join-Path $resultsDir 'results.csv'
    & python $generator $offPeak --profile off-peak --seed 42
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
    & python $generator $peak --profile peak --seed 42
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
    $benchmarkOptions = @()
    if ($FullSort) { $benchmarkOptions += '--full-sort' }
    & $java -cp $outputDir benchmark.PerformanceBenchmark $offPeak $peak $results @benchmarkOptions
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
    Write-Output "Benchmark results: $results"
    exit 0
}

if (-not $BuildOnly) {
    Push-Location -LiteralPath $PSScriptRoot
    try {
        $appOptions = @()
        if ($Customer) { $appOptions += '--customer' }
        & $java -cp "$outputDir;$ConnectorJar" parkingbookingsystem.ParkingBookingSystem @appOptions
        exit $LASTEXITCODE
    } finally {
        Pop-Location
    }
}
