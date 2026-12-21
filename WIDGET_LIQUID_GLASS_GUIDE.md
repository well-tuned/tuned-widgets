# Tuned Widgets — Liquid Glass Architecture & Widget Handover Guide

This document defines the **mandatory architecture and contract** for building any new widget in `well-tuned/tuned-widgets` so that every widget shares the exact same Liquid Glass look and works seamlessly with `well-tuned/tuned-wallpaperManager`.

---

## 1. Core Architecture: Transparent Widget + Wallpaper-Drawn Glass

All widgets use a **two-layer split architecture**:

1. **Widget layer (`tuned-widgets`) stays transparent** — it renders *only* foreground content (text, icons, vinyl disc, progress bar, clock digits, calendar grid) over an empty transparent backdrop image (`@id/tuned_blurred_bg`).
2. **Wallpaper layer (`tuned-wallpaperManager`) draws the actual Liquid Glass** — it receives each widget's exact screen coordinates, corner radius, launcher page index, and global glass parameters over a signature-protected broadcast, then renders the blurred/refracted/tinted glass panel behind the widget so it stays aligned across launcher swipes.

```
[WidgetBoundsAccessibilityService]
   Scans launcher screen for "Tuned Glass <style>" & tracks current page
        │
        ▼
[SwipeGlass.sync()]
   Broadcasts "com.tarek.tunedwallpaper.GLASS"
   (permission: com.tarek.tunedwallpaper.SYNC)
   with page, count, panels[], blur, bend, dispersion, tint, frost, ...
        │
        ▼
[tuned-wallpaperManager Live Wallpaper]
   Draws the Liquid Glass panel directly behind the transparent widget

Meanwhile, inside the widget:
[MediaState.buildWidgetGlassBackground()]
   ├── SwipeGlass.draws(style) == true  ──► returns 1x1 transparent Bitmap (wallpaper draws glass)
   └── SwipeGlass.draws(style) == false ──► fallback: ArtworkProcessor.createLiquidGlassCardBitmap()
                                            (or blurred album art / neutral frosted glass)
```

> **Never bake opaque card backgrounds, solid borders, or fake drop shadows directly into a widget layout XML.** Doing so breaks transparency and causes double-glass artifacts when the wallpaper app is drawing the real glass underneath.

---

## 2. Current Sync Status Between the Two Repos

- **`well-tuned/tuned-widgets` (`v1.24.0`+):** Already implements the full sender side (`SwipeGlass.java`, `WidgetBoundsAccessibilityService.java`, `MediaState.buildWidgetGlassBackground(...)`).
- **`well-tuned/tuned-wallpaperManager` (`v1.11.0`, restored from local `v1.7.0`):** Currently uses the legacy Canvas live wallpaper (`TunedLiveWallpaperService.java`) with `ACTION_WALLPAPER_OFFSET` and does **not** yet listen for `com.tarek.tunedwallpaper.GLASS`.
  - When adding live wallpaper-drawn glass support back to `tuned-wallpaperManager`, implement a receiver for `com.tarek.tunedwallpaper.GLASS` protected by `com.tarek.tunedwallpaper.SYNC` matching the exact contract in Section 5 below.
- **Shared signing key requirement:** Both apps **must** be signed with the shared Tuned release key via GitHub Actions (`release.yml`), otherwise Android rejects the signature-protected `com.tarek.tunedwallpaper.SYNC` permission. See `RELEASE_SIGNING.md`.

---

## 3. Reserved Widget Style IDs

Every widget **must** have a unique integer `style` ID. Never reuse an ID — `SwipeGlass`, `AppPrefs.saveStyleBounds`, and `WidgetBoundsAccessibilityService` all key on `style`.

| Style ID | Constant / Location | Widget | Shape Hint |
|---:|---|---|---|
| `0` | `AppPrefs.STYLE_VINYL_DISC` | Music — Vinyl Disc | Card (`21`) |
| `1` | `AppPrefs.STYLE_WIDE_GLASS` | Music — Wide Glass Bar | Card (`21`) |
| `2` | `AppPrefs.STYLE_MINIMAL_PILL` | Music — Minimal Pill | Pill (`50`) |
| `3` | `AppPrefs.STYLE_DIGITAL_CLOCK` | Time — Digital Clock | Card (`21`) |
| `4` | `AppPrefs.STYLE_ANALOG_CLOCK` | Time — Analog Clock | Card (`21`) |
| `5` | `AppPrefs.STYLE_TIME_PILL` | Time — Pill | Pill (`50`) |
| `6` | `AppPrefs.STYLE_CALENDAR_TODAY` | Calendar — Today | Card (`21`) |
| `7` | `AppPrefs.STYLE_CALENDAR_MONTH` | Calendar — Month | Card (`21`) |
| `8` | `AppPrefs.STYLE_CALENDAR_WEEK` | Calendar — Week | Pill (`50`) |
| `9` | `TunedGlassWidgets.YEAR` | Time — Year Progress | Card (`21`) |
| `10` | `TunedGlassWidgets.MONTH_PROGRESS` | Time — Month Progress | Card (`21`) |
| `11` | `TunedGlassWidgets.WORLD` | Time — World Clock | Card (`21`) |
| `12` | `TunedGlassWidgets.CALENDAR_SQUARE` | Calendar — Month Square (Sat) | Card (`21`) |
| `13` | `TunedGlassWidgets.CLOCK_GLASS_HORIZONTAL` | Time — Glass Digits (Horizontal) | Card (`21`) |
| `14` | `TunedGlassWidgets.CLOCK_GLASS_VERTICAL` | Time — Glass Digits (Vertical) | Card (`21`) |
| `15` | `TunedMusicWidgetProvider.STYLE_VINYL_COMPACT` | Music — Vinyl Compact (4x1) | Pill (`50`) |
| **`16+`** | **Next available** | New widgets start here | — |

---

## 4. Required Steps to Build a New Widget

### A. Layout XML (`app/src/main/res/layout/widget_<name>.xml`)
1. Use a transparent root container with ID `@+id/tuned_widget_root`.
2. Include an `ImageView` with ID `@+id/tuned_blurred_bg` sized to match the glass card area (`match_parent` for full-card widgets), with `scaleType="fitXY"` and **no** opaque background drawable.
3. Place all widget foreground content (text, icons, custom bitmaps, controls) **above** `@+id/tuned_blurred_bg`.
4. Do **not** hardcode static glass colors or borders inside the XML — all glass visuals come from the wallpaper engine (or the shared `MediaState` fallback).

```xml
<FrameLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:id="@+id/tuned_widget_root"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:padding="4dp">

    <!-- Transparent when SwipeGlass is active; fallback Liquid Glass bitmap otherwise -->
    <ImageView
        android:id="@+id/tuned_blurred_bg"
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        android:contentDescription="Tuned Glass"
        android:scaleType="fitXY" />

    <!-- Foreground content only -->
    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        android:gravity="center"
        android:orientation="vertical">
        <!-- Your TextViews / ImageViews here -->
    </LinearLayout>
</FrameLayout>
```

### B. Provider & Rendering
Always go through the shared helpers — **never** call `ArtworkProcessor` glass methods directly from a widget provider:

1. **Backdrop bitmap:**
   ```java
   Bitmap bg = MediaState.buildWidgetGlassBackground(context, style, outW, outH, cornerPx);
   views.setImageViewBitmap(R.id.tuned_blurred_bg, bg);
   ```
   - This automatically returns a `1×1` transparent bitmap when `SwipeGlass.draws(style)` is `true`, and falls back to `ArtworkProcessor.createLiquidGlassCardBitmap(...)` otherwise.
2. **Accessibility discovery marker (critical!):**
   ```java
   views.setContentDescription(R.id.tuned_blurred_bg, "Tuned Glass " + style);
   ```
   `WidgetBoundsAccessibilityService` matches the regex `Tuned Glass ([0-9]{1,2})` to detect the widget's exact screen `Rect` and launcher page. If you omit this line, the wallpaper app will never know where to draw the glass.
   > **Note:** When the project reaches style IDs `>= 100`, update the regex in `WidgetBoundsAccessibilityService.java` (`Tuned Glass ([0-9]{1,3})`).
3. **Register & clean up tracking:**
   - After `manager.updateAppWidget(appWidgetId, views);`, call:
     ```java
     SwipeGlass.track(appWidgetId, style);
     ```
   - In `onDeleted(Context context, int[] appWidgetIds)`, **always** call:
     ```java
     SwipeGlass.forget(appWidgetIds);
     ```
4. **Corner radius in `SwipeGlass.java`:**
   - Default panel radius sent to the wallpaper app is `21` (standard rounded card).
   - If your widget is pill-shaped, add your `style` ID to the pill check in `SwipeGlass.sync(...)` so it sends `50`.

### C. Music vs. Time/Calendar Providers
- **Music widgets:** Subclass `TunedMusicWidgetProvider`, return your unique `style` from `getStyle()`, and add your class to `ALL_PROVIDERS` in `TunedMusicWidgetProvider.java`.
- **Time / Calendar / Info widgets:** Add a `case` to `TunedGlassWidgets.updateWidget(...)`, add `updateProvider(...)` in `TunedGlassWidgets.refreshAllTimeAndCalendarWidgets(...)`, and subclass `AppWidgetProvider` following `GlassClockHorizontalWidgetProvider.java` (calling `TunedGlassWidgets.updateWidget(...)` in `onUpdate` and `SwipeGlass.forget(...)` in `onDeleted`).

### D. App Wiring
1. Create `app/src/main/res/xml/<name>_widget_info.xml` (`AppWidgetProviderInfo`).
2. Add strings to `app/src/main/res/values/strings.xml`.
3. Register the `<receiver>` in `app/src/main/AndroidManifest.xml`.
4. Add a preview/add card in `MainActivity.java` and `activity_main.xml`.

---

## 5. IPC Contract (`tuned-widgets` → `tuned-wallpaperManager`)

`SwipeGlass.sync(...)` sends a foreground broadcast:

- **Action:** `com.tarek.tunedwallpaper.GLASS`
- **Target package:** `com.tarek.tunedwallpaper`
- **Permission:** `com.tarek.tunedwallpaper.SYNC` (signature-level; requires matching shared release key)

### Extras

| Extra | Type | Meaning |
|---|---|---|
| `page` | `int` | Current launcher page index (from launcher SeekBar indicator) |
| `count` | `int` | Total launcher page count |
| `panels` | `int[]` | Flat array of active panels, **stride = 6**: `[page, left, top, right, bottom, cornerRadius]` in screen pixels. Empty array `new int[0]` clears all panels. |
| `blur` | `int` | Global blur radius (`AppPrefs.getBlurRadius`) |
| `bend` | `int` | Global refraction / bend (`AppPrefs.getGlassRefraction`) |
| `dispersion` | `int` | Global chromatic dispersion (`AppPrefs.getGlassDispersion`) |
| `tint` | `int` | Global tint amount (`AppPrefs.getGlassTint`) |
| `frost` | `boolean` | `true` for `MATERIAL_REGULAR` (frosted), `false` for `MATERIAL_CLEAR` |
| `shade`, `lens`, `saturation`, `contrast`, `rim`, `angle`, `glow`, `width` | `int` (optional) | Sent only if present in `tuned_widgets_prefs` |

### Fallback Wallpaper Provider
For fallback rendering (when `SwipeGlass.draws(style)` is `false`), `MediaState.loadWallpaperFromProvider(...)` reads:
- **URI:** `content://com.tarek.tunedwallpaper.provider/current_wallpaper`

---

## 6. Quick PR / Review Checklist for Any New Widget

- [ ] Unique `style` ID allocated (starting at `16`) and added to Section 3 above.
- [ ] Root layout uses `@id/tuned_widget_root`, transparent background, no hardcoded opaque card fill/border.
- [ ] Backdrop `ImageView` uses `@id/tuned_blurred_bg` populated only via `MediaState.buildWidgetGlassBackground(...)`.
- [ ] `views.setContentDescription(R.id.tuned_blurred_bg, "Tuned Glass " + style)` is set on every update.
- [ ] `SwipeGlass.track(appWidgetId, style)` called after `updateAppWidget`.
- [ ] `SwipeGlass.forget(appWidgetIds)` called in `onDeleted`.
- [ ] Pill widgets added to the `50` corner-radius condition in `SwipeGlass.java`.
- [ ] Receiver registered in `AndroidManifest.xml` with `appwidget.provider` metadata.
- [ ] Built and signed via GitHub Actions (`release.yml`) with the shared Tuned release key.
