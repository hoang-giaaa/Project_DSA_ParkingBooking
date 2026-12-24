param(
    [string]$ConnectorJar,
    [switch]$BuildOnly,
    [switch]$Test,
    [switch]$Demo,
    [switch]$Benchmark,
    [switch]$FullSort,
    [switch]$Customer,
    [switch]$Check,
    [switch]$CheckDatabase,
    [ValidateSet('Customer', 'Admin', 'All')][string]$IntegrationTest,
    [switch]$DemoDatabase
)

$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'scripts/runtime.ps1')
try {
    $modes = @($BuildOnly, $Test, $Demo, $Benchmark, $Customer, $Check, $CheckDatabase,
        [bool]$IntegrationTest) | Where-Object { $_ }
    if (@($modes).Count -gt 1) { throw 'Choose one mode per command.' }
    if ($FullSort -and -not $Benchmark) { throw '-FullSort requires -Benchmark.' }
    if ($DemoDatabase -and -not $IntegrationTest) { throw '-DemoDatabase requires -IntegrationTest.' }
    if ($IntegrationTest -and -not $DemoDatabase) {
        throw 'Integration tests write data. Use -IntegrationTest Customer|Admin|All -DemoDatabase with an isolated demo database.'
    }
    $jdk = Find-ProjectJdk
    $python = Find-ProjectPython
    if ($python) { $env:PARKING_PYTHON = $python }
    if (-not $ConnectorJar) { $ConnectorJar = Join-Path $PSScriptRoot 'lib/mysql-connector-j-8.4.0.jar' }
    $hasDriver = Test-Path -LiteralPath $ConnectorJar -PathType Leaf
    $hasConfig = Test-Path -LiteralPath (Join-Path $PSScriptRoot 'db.properties') -PathType Leaf
    if ($Check) {
        Write-Output ('JDK 17+: ' + $(if ($jdk) { $jdk.Compiler } else { 'MISSING OR BROKEN - set JAVA_HOME to a working JDK' }))
        Write-Output ('Python 3 (benchmark): ' + $(if ($python) { $python } else { 'MISSING OR BROKEN' }))
        Write-Output ('JDBC driver: ' + $(if ($hasDriver) { 'FOUND' } else { 'MISSING - put Connector/J in lib or pass -ConnectorJar' }))
        Write-Output ('db.properties: ' + $(if ($hasConfig) { 'FOUND (not yet validated)' } else { 'MISSING - copy database/db.properties.example and edit locally' }))
        Write-Output 'Use -CheckDatabase to verify MySQL connectivity and required columns (read-only).'
        if (-not $jdk -or -not $hasDriver -or -not $hasConfig) { exit 1 }
        exit 0
    }
    if (-not $jdk) { throw 'No working JDK 17+ found. Verify java -version and javac -version; fix JAVA_HOME or PATH. Broken Java launchers are not usable.' }
    if ($Benchmark -and -not $python) { throw 'Benchmark requires a working Python 3 on PATH.' }
    $needsDatabase = $CheckDatabase -or $IntegrationTest -or -not ($BuildOnly -or $Test -or $Demo -or $Benchmark)
    if ($needsDatabase) {
        if (-not $hasDriver) { throw 'Missing JDBC driver. Put mysql-connector-j-8.4.0.jar in lib/ or pass -ConnectorJar.' }
        $ConnectorJar = (Resolve-Path -LiteralPath $ConnectorJar).Path
        if (-not $hasConfig) { throw 'Copy database/db.properties.example to db.properties and configure MySQL before running this mode.' }
    }
    $sourceDir = Join-Path $PSScriptRoot 'backend/src'
    $outputDir = Join-Path $PSScriptRoot 'bin'
    $sources = @(Get-ChildItem -LiteralPath $sourceDir -Recurse -File -Filter '*.java' | ForEach-Object { $_.FullName })
    if ($Test -or $IntegrationTest) {
        $sources += @(Get-ChildItem -LiteralPath (Join-Path $PSScriptRoot 'backend/tests') -Recurse -File -Filter '*.java' | ForEach-Object { $_.FullName })
    }
    New-Item -Path $outputDir -ItemType Directory -Force | Out-Null
    & $jdk.Compiler --release 17 -encoding UTF-8 -d $outputDir @sources
    if ($LASTEXITCODE -ne 0) { throw ('Java compilation failed (exit ' + $LASTEXITCODE + ').') }
    if ($BuildOnly) { Write-Output 'Build passed.'; exit 0 }
    Push-Location -LiteralPath $PSScriptRoot
    try {
        if ($Test) {
            foreach ($suite in @('PhaseTwoTests', 'PhaseThreeTests', 'database.ConfigurationTests', 'ServiceValidationTests')) {
                & $jdk.Runtime -cp $outputDir $suite
                if ($LASTEXITCODE -ne 0) { throw ('Test failed: ' + $suite) }
            }
        } elseif ($CheckDatabase) {
            & $jdk.Runtime -cp "$outputDir;$ConnectorJar" database.DatabaseCheck
            if ($LASTEXITCODE -ne 0) { throw 'Database check failed; no data was reset.' }
        } elseif ($IntegrationTest) {
            $suites = if ($IntegrationTest -eq 'All') { @('Customer', 'Admin') } else { @($IntegrationTest) }
            foreach ($suite in $suites) {
                $property = '-Dparking.' + $suite.ToLowerInvariant() + 'Test=true'
                & $jdk.Runtime $property -cp "$outputDir;$ConnectorJar" ($suite + 'FlowTests')
                if ($LASTEXITCODE -ne 0) { throw ('Integration test failed: ' + $suite) }
            }
        } elseif ($Demo) {
            & $jdk.Runtime -cp $outputDir parkingbookingsystem.RouteDemoFrame
            if ($LASTEXITCODE -ne 0) { throw 'Route demo failed.' }
        } elseif ($Benchmark) {
            $directory = Join-Path $outputDir ('benchmark-' + [guid]::NewGuid().ToString('N'))
            New-Item -Path $directory -ItemType Directory | Out-Null
            $offPeak = Join-Path $directory 'off-peak.csv'
            $peak = Join-Path $directory 'peak.csv'
            $results = Join-Path $directory 'results.csv'
            foreach ($profile in @('off-peak', 'peak')) {
                $destination = if ($profile -eq 'peak') { $peak } else { $offPeak }
                & $python 'backend/benchmark/generate_benchmark_requests.py' $destination --profile $profile --seed 42
                if ($LASTEXITCODE -ne 0) { throw ('Dataset generation failed: ' + $profile) }
            }
            $options = @()
            if ($FullSort) { $options += '--full-sort' }
            & $jdk.Runtime -cp $outputDir benchmark.PerformanceBenchmark $offPeak $peak $results @options
            if ($LASTEXITCODE -ne 0) { throw 'Benchmark failed.' }
            Write-Output "Benchmark results: $results"
        } else {
            & $jdk.Runtime -cp "$outputDir;$ConnectorJar" parkingbookingsystem.ParkingBookingSystem
            if ($LASTEXITCODE -ne 0) { throw 'Application failed.' }
        }
    } finally { Pop-Location }
    exit 0
} catch {
    Write-Error $_ -ErrorAction Continue
    exit 1
}
