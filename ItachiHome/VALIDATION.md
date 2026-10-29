# Validation of the 1.1-icons source

Checked in the cloud environment on 29 October 2026:

- Full Android release build: `lintRelease assembleRelease` — BUILD SUCCESSFUL.
- Android SDK 34, Build Tools 34.0.0, Gradle 8.9, Android Gradle Plugin 8.5.2, Temurin JDK 21.0.8.
- Timing, blink envelope and D-pad boundary test program: 289 checks passed for preview 1.0;
  those implementations are unchanged by the icon update.
- Android release lint: 0 errors, 5 warnings. Warnings concern fixed TV orientation / opaque-theme
  attributes, vector banner size, backup behavior on newer Android and a programmatic view constructor.
- Generated APK signature verified using APK Signature Scheme v2.
- Generated APK is 234,569 bytes; package tv.itachi.home, version code 2, min SDK 26,
  target SDK 34; no requested permissions.
- The three image assets exactly match the uploaded JPEG bytes; rotation happens in Android rendering.
- Changes are confined to the standalone ItachiHome folder on the delivery branch.

The APK is deliberately excluded from the source archive; build locally to use your Windows signing key.
The Windows PowerShell scripts were reviewed but cannot be executed on this Linux machine.
The user reported preview 1.0 working on the TV. The 1.1-icons pictograms have not yet been checked
on an emulator or TV. Compilation and pure-Java checks do not
establish correct eye alignment, natural blinking, smooth animation, input switching or wake behavior
on the real OnePlus TV. Follow README.md's preview procedure before selecting this app as Home.
