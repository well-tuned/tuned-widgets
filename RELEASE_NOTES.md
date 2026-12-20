# Tuned Widgets 1.22.1
Version code 27. Swipe regression fix following 1.22.0.

- Retain discovered glass widget page positions through empty/transitional HyperOS accessibility snapshots.
- Recover the launcher scan when the swipe ends or its final callback is lost, and explicitly resynchronize the wallpaper renderer.
- Preserve the local alignment path for legacy or unavailable live renderers. Use actual wallpaper page hints when a launcher has no accessible page indicator.
- Keep the compact 4×1 Vinyl Bar and frameless optical clock digits introduced in 1.22.0.
- Same permanent signing certificate and in-place upgrade.

Install with Tuned Wallpaper Manager 1.10.1 for updated live swipe handling. CI includes a page-discovery regression test and verifies the APK signature. Physical launcher/device verification is still required.
