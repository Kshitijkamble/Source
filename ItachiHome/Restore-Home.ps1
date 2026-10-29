param(
    [Parameter(Mandatory=$true)][string]$ToolsRoot,
    [Parameter(Mandatory=$true)][string]$TvHost,
    [ValidateSet('com.gathin.tvhome','com.google.android.tvlauncher')][string]$HomePackage = 'com.gathin.tvhome'
)
$ErrorActionPreference = 'Stop'
$ToolsRoot = (Resolve-Path $ToolsRoot).Path
$py = Join-Path $ToolsRoot 'tools\venv\Scripts\python.exe'
$tv = Join-Path $ToolsRoot 'tools\tv.py'
$env:TV_HOST = $TvHost
$enabled = & $py -I $tv "pm enable --user 0 $HomePackage"
$enabled | Write-Output
if ($LASTEXITCODE -ne 0 -or "$enabled" -notmatch 'new state: enabled') { throw 'Could not enable fallback. Inspect the TV output.' }
$home = & $py -I $tv "cmd package set-home-activity --user 0 $HomePackage"
$home | Write-Output
if ($LASTEXITCODE -ne 0 -or "$home" -notmatch 'Success') { throw 'Could not set fallback Home. Inspect the TV output.' }
& $py -I $tv 'input keyevent KEYCODE_HOME'
Write-Host 'Press Home on the physical remote and verify the fallback appears.'
