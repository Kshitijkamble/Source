param(
    [Parameter(Mandatory=$true)][string]$ToolsRoot,
    [Parameter(Mandatory=$true)][string]$TvHost
)
$ErrorActionPreference = 'Stop'
$ToolsRoot = (Resolve-Path $ToolsRoot).Path
$py = Join-Path $ToolsRoot 'tools\venv\Scripts\python.exe'
$tv = Join-Path $ToolsRoot 'tools\tv.py'
$push = Join-Path $ToolsRoot 'tools\b64push.py'
$apk = Join-Path $PSScriptRoot 'app\build\outputs\apk\release\app-release.apk'
if (-not (Test-Path $apk)) { throw 'Run Build.ps1 successfully first.' }
if (-not (Test-Path $py)) { throw 'ToolsRoot must point to your working cleanyourtv folder.' }
$env:TV_HOST = $TvHost
& $py -I $push $apk /data/local/tmp/itachi-home.apk
if ($LASTEXITCODE -ne 0) { throw 'APK transfer failed.' }
$result = & $py -I $tv 'pm install -r /data/local/tmp/itachi-home.apk'
$result | Write-Output
if ($LASTEXITCODE -ne 0 -or "$result" -notmatch '(?m)^Success\s*$') { throw 'Installation failed. Existing launchers were left unchanged.' }
& $py -I $tv 'rm -f /data/local/tmp/itachi-home.apk'
$started = & $py -I $tv 'am start -W -n tv.itachi.home/.MainActivity'
$started | Write-Output
if ($LASTEXITCODE -ne 0 -or "$started" -notmatch 'Status: ok' -or "$started" -match '(?m)^Error') {
    throw 'Could not open preview. Existing Home was left unchanged.'
}
Write-Host 'Preview opened. Home default and enabled packages were not changed.'
