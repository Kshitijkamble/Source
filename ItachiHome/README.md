# Itachi Home — device-test preview

A separate offline Android TV launcher for your OnePlus Y Series, Android 11. Package: `tv.itachi.home`.
It installs alongside `com.gathin.tvhome` and the stock Home. Installation does not change the default
Home, disable a package, enable an accessibility helper, or modify your previous launcher source.

## Included

- All three supplied JPEGs, rotated upright at runtime, filling the TV with a slight center crop.
- Five-minute rotation, including time spent in apps; one wallpaper remains decoded at a time.
- Four dock apps: Live TV, Netflix, Prime Video, YouTube. Installed TV apps appear below.
- White vector symbols / dock wordmarks without tile boxes. The lower app grid uses pictograms
  (star, play, film, browser, folder, gamepad, cast, music, settings); unknown apps use a nine-dot symbol.
  These are simplified marks, not an extracted official monochrome icon collection.
- Focused logo grows and its name appears below. A red radial spotlight follows focus.
- A clock with vertically rolling seconds, updated each second with a short animation.
- Subtle iris tracking, irregular blinks, and a two-turn Sharingan spin on first entry / screen wake.
- A 180 ms wallpaper / icon zoom and fade before app launch. The launched app controls its own first frame.
- Deterministic four-column D-pad navigation, focus memory, Inputs, Wi-Fi and Settings.

## Build on Windows

Extract this project into a NEW writable folder, for example `%USERPROFILE%\ItachiHome`.
Do not extract over `cleanyourtv`. Keep its backups, recovery records and existing working launcher APK.
Requires JDK 17+ (your JDK 21 works), Android SDK Platform 34, Build Tools 34.0.0 and Internet for Gradle.

In PowerShell, from this extracted folder:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-21'
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
powershell -ExecutionPolicy Bypass -File .\Build.ps1
```

This runs the timing / navigation checks, Android release lint, and a release build signed with your
local Android debug key. The wrapper verifies its pinned Gradle distribution SHA-256.
No APK is included: build from this source on your computer.

## Install as a preview, without changing Home

Keep the TV awake and ADB authorized. Use your real `cleanyourtv` folder and the TV's current IP:

```powershell
powershell -ExecutionPolicy Bypass -File .\Install-Preview.ps1 -ToolsRoot 'C:\WINDOWS\system32\cleanyourtv' -TvHost '<TV-IP>'
```

If installation reports a verification failure, stop. Do not bypass verification.
To capture the preview, run from your `cleanyourtv` folder:

```powershell
tools\venv\Scripts\python.exe -I tools\tv.py --screenshot shots\itachi-preview.png
```

Pressing physical Home should still return to the previously selected launcher. Android may instead
show a launcher chooser after a new HOME app is installed; choose your previous launcher during testing.
To reopen the preview:
`tools\venv\Scripts\python.exe -I tools\tv.py "am start -W -n tv.itachi.home/.MainActivity"`.

## Device checks still required

This is a preview, not a TV-validated release. Check all three wallpapers over 15 minutes, eye alignment
and blink appearance (the masks are approximations over flat art), eye focus movement, wake spin, clock
seconds, D-pad at every row edge, app launch / return, streaming playback, HDMI input switching and the
physical remote's buttons. A screenshot cannot verify animation smoothness or wake behavior.

Animations run at up to 30 fps only while moving, blinking, spinning or rolling; they stop on pause.
No network, background service, video or blur is used. Actual RAM and frame pacing need TV measurement.
Android may expose only some physical inputs to third-party apps; use the original remote Input button
if the input chooser is incomplete. Wi-Fi shows a generic label, without asking for location access.

After all checks pass, set Home manually from `cleanyourtv`:

```powershell
tools\venv\Scripts\python.exe -I tools\tv.py "cmd package set-home-activity --user 0 tv.itachi.home/.MainActivity"
```

Press physical Home, inspect resumed activity and take another screenshot before claiming takeover.
Keep both fallback launchers enabled. Reboot once after state has settled and verify Home, ADB, Live TV,
HDMI, casting, Assistant, streaming and the real remote again. Only then close ADB per `cleanyourtv/PROMPT.md`.

## Restore the previous Home

From this project, using your real TV IP:

```powershell
powershell -ExecutionPolicy Bypass -File .\Restore-Home.ps1 -ToolsRoot 'C:\WINDOWS\system32\cleanyourtv' -TvHost '<TV-IP>'
```

Use `-HomePackage com.google.android.tvlauncher` for stock Home instead. No app is uninstalled and the
two prior cleanup batches are not undone. Use the original `tools\restore.ps1` with each original batch
list for those; preserve the matching recovery records.

## Customize

Replace `app/src/main/assets/wallpaper1.jpg` through `wallpaper3.jpg`, then rebuild. The current images
are sideways originals rotated -90 degrees in `SceneView.java`. Its `eyes` table contains landscape
iris centers, radii and blink dimensions referenced to 1308 px width; new art needs new coordinates.
`SceneMath.ROTATION_MS` controls rotation. `MainActivity.DOCK` and `DOCK_LABELS` control dock order.
`LogoView.java` draws the white marks. No downloaded images or animation data are fetched on the TV.

User-supplied artwork retains its original rights and is bundled for this personal build. The Gradle
wrapper was copied from cleanyourtv; its MIT notice is in GRADLE-WRAPPER-LICENSE.txt. This project has
no changes intended for the upstream cleanyourtv repository.
