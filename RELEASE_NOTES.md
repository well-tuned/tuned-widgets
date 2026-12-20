# Tuned Widgets 1.22.3 — restore local Liquid Glass and frameless clock
- Fix the transparent-card regression: all regular widgets always draw their existing local blurred/refracted wallpaper bitmap, never a transparent placeholder based solely on Wallpaper Manager being active.
- Horizontal/vertical glass clocks are frameless; sample the wallpaper and apply the optical effect to the digit shapes themselves, with fit-center alignment.
- Refresh widgets after app replacement to remove previously cached transparent RemoteViews. Continue using launcher bounds and wallpaper change broadcasts for local alignment after movement.
- No new wallpaper shader, no changes to Wallpaper Manager, and no change to the original shared signing key. Continue using Wallpaper Manager 1.10.2.
- The local rendering approach does not promise continuous real-time refraction during a swipe; the launcher moves the widget surface and its crop is realigned when positions are discovered. Real visual verification is required on the device. The 4×1 Vinyl Bar remains rolled back.
