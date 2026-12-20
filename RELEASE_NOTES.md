# Tuned Widgets 1.21.0

Version code: 24. Android 8.0+ (API 26), target API 35.

## Changes
- Horizontal and vertical Glass Digits clocks now use the shared live wallpaper panel, with the digits as an independent foreground. Existing clock font, style, size and spacing preferences remain available. The clocks now use a glass card instead of a frameless wallpaper crop.
- Vinyl playback is driven by a monotonic animation clock and a cached disc bitmap, with a 50 ms target frame interval. Progress is synchronized to the media session position, timestamp and playback speed; the vinyl and wide player receive partial updates, without rebuilding the glass backdrop for every frame.
- Added Week Progress and Day Progress, using the shared glass renderer and minute scheduler. Week boundaries follow the phone's locale.
- Media-only callbacks no longer refresh every clock/calendar widget.

## Verification
Resources linked with Android SDK 35 AAPT2, Java sources compiled against SDK 35, and D8 produced an APK with package `com.tarek.tunedwidgets`, version code 24 and version name 1.21.0. The Gradle build could not resolve Android Gradle Plugin in the build environment, so the verification APK was assembled from the same sources with those SDK tools. A device/launcher test is still required (particularly HyperOS swipes, media animation, pause/resume and a track seek).

## Signing and publishing
The prior v1.20.0 APK is signed with the following certificate SHA-256:
`9734f2c6d2f9ab37442ef568029f8a7090355ac58c06d28fedc17d53136eb8d0`.

Tuned Wallpaper Manager's SYNC permission is signature-protected. Sign with the **same original signing key** to preserve both in-place upgrades and cross-app glass synchronization. Do not distribute a replacement debug key. The pre-release asset is a zip-aligned **unsigned** APK; it cannot be installed until signed.

On the original developer machine use `./gradlew assembleRelease` (or `gradlew.bat assembleRelease` on Windows), which uses the existing debug key as configured in the project. Alternatively sign the unsigned asset using SDK build-tools `apksigner sign --ks /path/to/original/debug.keystore --ks-key-alias androiddebugkey --out tuned-widgets-v1.21.0.apk tuned-widgets-v1.21.0-unsigned.apk` and verify `apksigner verify --print-certs tuned-widgets-v1.21.0.apk`. Confirm the certificate above before replacing the pre-release asset and marking it as the latest stable release.
