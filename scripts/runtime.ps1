# Shared by run.ps1. Resolve actual executables and reject broken PATH shims.
function Get-ToolVersion([string]$Executable, [string]$Argument, [string]$Pattern) {
    $process = New-Object System.Diagnostics.Process
    $process.StartInfo = New-Object System.Diagnostics.ProcessStartInfo
    $process.StartInfo.FileName = $Executable
    $process.StartInfo.Arguments = $Argument
    $process.StartInfo.UseShellExecute = $false
    $process.StartInfo.CreateNoWindow = $true
    $process.StartInfo.RedirectStandardOutput = $true
    $process.StartInfo.RedirectStandardError = $true
    try {
        if (-not $process.Start()) { return $null }
        if (-not $process.WaitForExit(10000)) { $process.Kill(); return $null }
        $output = $process.StandardOutput.ReadToEnd() + $process.StandardError.ReadToEnd()
        if ($process.ExitCode -ne 0 -or $output -notmatch $Pattern) { return $null }
        return [int]$Matches[1]
    } catch { return $null } finally { $process.Dispose() }
}

function Find-ProjectJdk {
    $candidates = @()
    if ($env:JAVA_HOME) { $candidates += Join-Path $env:JAVA_HOME 'bin' }
    $localJdkFile = Join-Path (Split-Path $PSScriptRoot) '.java-home'
    if (Test-Path -LiteralPath $localJdkFile -PathType Leaf) {
        $localJdk = (Get-Content -LiteralPath $localJdkFile -Raw).Trim()
        if ($localJdk) { $candidates += Join-Path $localJdk 'bin' }
    }
    foreach ($name in @('javac.exe', 'java.exe')) {
        $commands = @(Get-Command $name -CommandType Application -All -ErrorAction SilentlyContinue)
        foreach ($command in $commands) { $candidates += Split-Path $command.Source }
    }
    foreach ($directory in ($candidates | Select-Object -Unique)) {
        $compiler = Join-Path $directory 'javac.exe'
        $runtime = Join-Path $directory 'java.exe'
        if (-not (Test-Path -LiteralPath $compiler -PathType Leaf) -or
            -not (Test-Path -LiteralPath $runtime -PathType Leaf)) { continue }
        $compilerVersion = Get-ToolVersion $compiler '-version' 'javac\s+(\d+)'
        $runtimeVersion = Get-ToolVersion $runtime '-version' 'version\s+"(\d+)'
        if ($compilerVersion -ge 17 -and $runtimeVersion -ge $compilerVersion) {
            return [pscustomobject]@{ Compiler = $compiler; Runtime = $runtime; Version = $compilerVersion }
        }
    }
    return $null
}

function Find-ProjectPython {
    $localPython = Join-Path (Split-Path $PSScriptRoot) '.venv/Scripts/python.exe'
    if ((Test-Path -LiteralPath $localPython -PathType Leaf) -and
        (Get-ToolVersion $localPython '--version' 'Python\s+(\d+)') -ge 3) { return $localPython }
    $commands = @(Get-Command python.exe -CommandType Application -All -ErrorAction SilentlyContinue)
    foreach ($command in $commands) {
        $version = Get-ToolVersion $command.Source '--version' 'Python\s+(\d+)'
        if ($version -ge 3) { return $command.Source }
    }
    return $null
}
