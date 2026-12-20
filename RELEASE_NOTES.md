# Tuned Widgets 1.21.1

Version code: 25. Android 8.0+ (API 26), target API 35.

## Changes
- Horizontal and vertical Glass Digits clocks now use the shared live wallpaper panel, with the digits as an independent foreground. Existing clock font, style, size and spacing preferences remain available. The clocks now use a glass card instead of a frameless wallpaper crop.
- Vinyl playback is driven by a monotonic animation clock and a cached disc bitmap, with a 50 ms target frame interval. Progress is synchronized to the media session position, timestamp and playback speed; the vinyl and wide player receive partial updates, without rebuilding the glass backdrop for every frame.
- Added Week Progress and Day Progress, using the shared glass renderer and minute scheduler. Week boundaries follow the phone's locale.
- Media-only callbacks no longer refresh every clock/calendar widget.

## Verification
Resources linked with Android SDK 35 AAPT2, Java sources compiled against SDK 35, and D8 produced an APK with package `com.tarek.tunedwidgets`, version code 25 and version name 1.21.1. The Gradle build could not resolve Android Gradle Plugin in the build environment, so the verification APK was assembled from the same sources with those SDK tools. A device/launcher test is still required (particularly HyperOS swipes, media animation, pause/resume and a track seek).

## Signing migration
The new permanent release key is shared with Tuned Wallpaper Manager. See RELEASE_SIGNING.md for the enforced fingerprint, secure CI and required migration from legacy debug-signed builds.
