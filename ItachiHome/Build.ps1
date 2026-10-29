param([string]$Sdk = $env:ANDROID_HOME)
$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
try {
    if (-not $Sdk) { $Sdk = Join-Path $env:LOCALAPPDATA 'Android\Sdk' }
    if (-not (Test-Path (Join-Path $Sdk 'platforms\android-34\android.jar'))) {
        throw 'Install Android SDK Platform 34 in Android Studio SDK Manager, then rerun.'
    }
    if (-not $env:JAVA_HOME) {
        $savedPreference = $ErrorActionPreference
        try {
            $ErrorActionPreference = 'Continue'
            $javaInfo = & java -XshowSettings:properties -version 2>&1
        } finally { $ErrorActionPreference = $savedPreference }
        $homeLine = $javaInfo | Select-String '^\s*java.home\s*=\s*(.+)$' | Select-Object -First 1
        if ($homeLine) { $env:JAVA_HOME = $homeLine.Matches[0].Groups[1].Value.Trim() }
    }
    if (-not (Test-Path "$env:JAVA_HOME\bin\javac.exe")) { throw 'Set JAVA_HOME to a JDK 17+.' }
    "sdk.dir=$($Sdk.Replace('\','/'))" | Set-Content -Encoding ascii local.properties
    New-Item -ItemType Directory -Force build\logic-tests | Out-Null
    & "$env:JAVA_HOME\bin\javac.exe" -d build\logic-tests app\src\main\java\tv\itachi\home\SceneMath.java tests\SceneMathTest.java
    if ($LASTEXITCODE -ne 0) { throw 'Logic test compilation failed.' }
    & "$env:JAVA_HOME\bin\java.exe" -cp build\logic-tests tv.itachi.home.SceneMathTest
    if ($LASTEXITCODE -ne 0) { throw 'Logic tests failed.' }
    & .\gradlew.bat --no-daemon lintRelease assembleRelease --console=plain
    if ($LASTEXITCODE -ne 0) { throw 'Android build or lint failed. Do not install.' }
    Get-Item app\build\outputs\apk\release\app-release.apk | Select-Object FullName, Length
} finally { Pop-Location }
