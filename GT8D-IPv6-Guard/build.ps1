$ErrorActionPreference = 'Stop'
$buildScript = Join-Path $PSScriptRoot 'build.py'
$launcher = Get-Command py -CommandType Application -ErrorAction SilentlyContinue | Select-Object -First 1
if ($launcher) {
    & $launcher.Source -3 $buildScript @args
} else {
    $python = Get-Command python -CommandType Application -ErrorAction SilentlyContinue | Select-Object -First 1
    if (!$python) {
        $python = Get-Command python3 -CommandType Application -ErrorAction SilentlyContinue | Select-Object -First 1
    }
    if (!$python) {
        throw 'Python 3.10 or later is required.'
    }
    & $python.Source $buildScript @args
}
exit $LASTEXITCODE
