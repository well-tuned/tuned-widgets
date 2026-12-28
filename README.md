# Tuned Widgets

Lightweight, zero-dependency Android home screen widgets designed with **true Liquid Glass** optics — floating smoothly over your wallpaper in real time.

When paired with **[Tuned Wallpaper Manager](https://github.com/well-tuned/tuned-wallpaperManager)**, each widget stays completely transparent while the live wallpaper renders blurred, refracted, rim-lit glass panels directly behind it — staying aligned as you swipe between home screen pages (including Google Discover).

## Screenshots

| Home Screen (Liquid Glass) | Widget Gallery | Liquid Glass Optics |
| :---: | :---: | :---: |
| <img src="docs/screenshots/home-liquid-glass.png" width="260" alt="Home Screen with Liquid Glass widgets" /> | <img src="docs/screenshots/app-gallery.png" width="260" alt="Tuned Widgets app gallery" /> | <img src="docs/screenshots/liquid-glass-settings.png" width="260" alt="Liquid Glass optical settings" /> |

## Features

- **Music Widgets** — Syncs with YouTube Music, YT Music Morphe, ReVanced, or any player you pick:
  - **Vinyl Disc (4×2 & 4×1 Compact):** Smoothly spinning album-art vinyl record with play/pause tap, prev/next controls, live progress bar, and multiple progress bar styles (`Glow Pill`, `Waveform Bars`, `Minimal Line`, `Segmented Pills`, `Aurora Wave`, `Squiggly Wave`).
  - **Wide Glass Bar & Minimal Pill:** Clean frosted cards with dynamic album-color accent extraction or custom tint.
- **Time Widgets:**
  - **Frameless Liquid Glass Clocks (Vertical & Horizontal):** Crisp optical digits with customizable font, visual style, digit size, spacing/gap, and **opacity (10%–100%)**.
  - **Digital Clock, Analog Clock, Time Pill & World Clock.**
- **Calendar & Progress Widgets:**
  - **Today, Month, Square Month (Sat start), Week Strip, Year Progress & Month Progress.**
- **Real-Time Liquid Glass Optics:**
  - Controls for blur radius, refraction/lens width, chromatic dispersion, contrast, tint, material (`Regular` frosted / `Clear`), rim light, light angle, soft rim glow, and live preview.
- **Automatic Alignment & Fallback:**
  - Built-in accessibility alignment automatically detects widget bounds and launcher pages (including HyperOS), with a manual drag-to-align fallback and pure-SDK local glass fallback when no live wallpaper is active.
- **Tiny & Pure Android SDK:** Zero external runtime dependencies, fast startup, and built-in GitHub Releases updater.

## How It Works

1. Install **both** `tuned-widgets` and [`tuned-wallpaperManager`](https://github.com/well-tuned/tuned-wallpaperManager) from their GitHub Releases (both are signed with the same release key so they can share the signature-protected `com.tarek.tunedwallpaper.SYNC` permission).
2. In **Tuned Wallpaper Manager**, pick your wallpaper folder, single image, or video and apply it as the live wallpaper.
3. In **Tuned Widgets**:
   - Grant **Notification Access** for live music playback & album art sync.
   - Enable the **Tuned Widgets Accessibility Service** so the glass panels align automatically with your widgets on the home screen.
   - Add any combination of widgets directly from the app gallery.

> **Tip for Xiaomi / HyperOS users:** Enable **Autostart** and set **Battery saver → No restrictions** for both apps so HyperOS doesn't pause widget alignment in the background.

## Documentation

- [Liquid Glass Widget Architecture & Handover Guide](WIDGET_LIQUID_GLASS_GUIDE.md)
- [Release Signing & CI Workflow](RELEASE_SIGNING.md)
