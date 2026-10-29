# Validation of the packaged source

Checked in the cloud environment on 29 October 2026:

- Full Android release build: `lintRelease assembleRelease` — BUILD SUCCESSFUL.
- Android SDK 34, Build Tools 34.0.0, Gradle 8.9, Android Gradle Plugin 8.5.2, Temurin JDK 21.0.8.
- Timing, blink envelope and D-pad boundary test program: 289 checks passed.
- Android release lint: 0 errors, 5 warnings. Warnings concern fixed TV orientation / opaque-theme
  attributes, vector banner size, backup behavior on newer Android and a programmatic view constructor.
- Generated APK signature verified using APK Signature Scheme v2.
- Generated APK is 232,993 bytes; package tv.itachi.home, min SDK 26, target SDK 34; no requested permissions.
- The three image assets exactly match the uploaded JPEG bytes; rotation happens in Android rendering.
- Both pre-existing repository checkouts remained unchanged.

The APK is deliberately excluded from the source archive; build locally to use your Windows signing key.
The Windows PowerShell scripts were reviewed but cannot be executed on this Linux machine.
No emulator or TV run has been performed for this custom app. Compilation and pure-Java checks do not
establish correct eye alignment, natural blinking, smooth animation, input switching or wake behavior
on the real OnePlus TV. Follow README.md's preview procedure before selecting this app as Home.
