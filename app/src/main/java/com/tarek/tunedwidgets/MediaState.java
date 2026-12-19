package com.tarek.tunedwidgets;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.SystemClock;

import java.io.InputStream;
import java.util.Locale;

public final class MediaState {

    public static final Uri WALLPAPER_PROVIDER_URI =
            Uri.parse("content://com.tarek.tunedwallpaper.provider/current_wallpaper");

    public static volatile String title = "Tuned Widgets";
    public static volatile String artist = "Play a song in YouTube Music";
    public static volatile String activePackage = null;
    public static volatile long durationMs = 0L;
    public static volatile long positionMs = 0L;
    public static volatile long lastUpdateElapsedMs = 0L;
    public static volatile boolean isPlaying = false;
    public static volatile float vinylAngle = 0f;
    public static volatile float liveSwipeX = -1f; // -1 = not receiving live swipe yet
    public static volatile float liveSwipeY = -1f;
    public static volatile int extractedAccentColor = ArtworkProcessor.DEFAULT_ACCENT_COLOR;
    public static volatile int accentColor = ArtworkProcessor.DEFAULT_ACCENT_COLOR;
    public static volatile Bitmap rawArt = null;
    public static volatile Bitmap wallpaperBitmap = null;
    public static volatile Bitmap discBitmap = null;
    public static volatile Bitmap squareArtBitmap = null;
    public static volatile Bitmap blurredBgBitmap = null;
    public static volatile Bitmap blurredPillBgBitmap = null;

    private static int cachedAccent = -1;
    private static int cachedBlurRadius = -1;
    private static int cachedBackdrop = -1;
    private static int cachedRefraction = -1;
    private static int cachedDispersion = -1;
    private static int cachedTint = -1;
    private static int cachedMaterial = -1;
    private static int cachedOffsetX = -1;
    private static int cachedOffsetY = -1;

    private MediaState() {
    }

    public static boolean loadWallpaperFromProvider(Context context) {
        try (InputStream is = context.getContentResolver().openInputStream(WALLPAPER_PROVIDER_URI)) {
            if (is == null) {
                return false;
            }
            Bitmap bmp = BitmapFactory.decodeStream(is);
            if (bmp != null) {
                wallpaperBitmap = bmp;
                return true;
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    public static void ensureBitmaps(Context context) {
        int desiredMode = AppPrefs.getAccentMode(context);
        int blurRadius = AppPrefs.getBlurRadius(context);
        int backdrop = AppPrefs.getBackdropMode(context);
        int refraction = AppPrefs.getGlassRefraction(context);
        int dispersion = AppPrefs.getGlassDispersion(context);
        int tint = AppPrefs.getGlassTint(context);
        int material = AppPrefs.getGlassMaterial(context);
        int offsetX = AppPrefs.getWallpaperOffsetX(context);
        int offsetY = AppPrefs.getWallpaperOffsetY(context);
        int desiredAccent = desiredMode == AppPrefs.ACCENT_AUTO ? extractedAccentColor : desiredMode;
        accentColor = desiredAccent;

        if (backdrop == AppPrefs.BACKDROP_LIQUID_GLASS
                && (wallpaperBitmap == null || wallpaperBitmap.isRecycled())) {
            loadWallpaperFromProvider(context);
        }

        if (blurredBgBitmap != null && !blurredBgBitmap.isRecycled()
                && discBitmap != null && !discBitmap.isRecycled()
                && squareArtBitmap != null && !squareArtBitmap.isRecycled()
                && blurredPillBgBitmap != null && !blurredPillBgBitmap.isRecycled()
                && cachedAccent == desiredAccent
                && cachedBlurRadius == blurRadius
                && cachedBackdrop == backdrop
                && cachedRefraction == refraction
                && cachedDispersion == dispersion
                && cachedTint == tint
                && cachedMaterial == material
                && cachedOffsetX == offsetX
                && cachedOffsetY == offsetY) {
            return;
        }

        rebuildBitmaps(desiredAccent, blurRadius, backdrop, refraction, dispersion, tint, material, offsetX, offsetY);
    }

    public static void updateArtwork(Context context, Bitmap art) {
        if (art == null || art.isRecycled()) {
            return;
        }
        if (rawArt != null && !rawArt.isRecycled() && art.sameAs(rawArt)) {
            ensureBitmaps(context);
            return;
        }
        rawArt = art;
        extractedAccentColor = ArtworkProcessor.extractAccentColor(art);
        forceRebuild(context);
    }

    public static void forceRebuild(Context context) {
        int desiredMode = AppPrefs.getAccentMode(context);
        int blurRadius = AppPrefs.getBlurRadius(context);
        int backdrop = AppPrefs.getBackdropMode(context);
        int refraction = AppPrefs.getGlassRefraction(context);
        int dispersion = AppPrefs.getGlassDispersion(context);
        int tint = AppPrefs.getGlassTint(context);
        int material = AppPrefs.getGlassMaterial(context);
        int offsetX = AppPrefs.getWallpaperOffsetX(context);
        int offsetY = AppPrefs.getWallpaperOffsetY(context);
        if (backdrop == AppPrefs.BACKDROP_LIQUID_GLASS) {
            loadWallpaperFromProvider(context);
        }
        accentColor = desiredMode == AppPrefs.ACCENT_AUTO ? extractedAccentColor : desiredMode;
        rebuildBitmaps(accentColor, blurRadius, backdrop, refraction, dispersion, tint, material, offsetX, offsetY);
    }

    private static void rebuildBitmaps(
            int accent,
            int blurRadius,
            int backdropMode,
            int refraction,
            int dispersion,
            int tint,
            int material,
            int offsetX,
            int offsetY
    ) {
        discBitmap = ArtworkProcessor.createCircularDiscBitmap(rawArt, accent);
        squareArtBitmap = ArtworkProcessor.createRoundedSquareArtBitmap(rawArt, 220, 32f, accent);

        Bitmap sourceForGlass = (backdropMode == AppPrefs.BACKDROP_LIQUID_GLASS
                && wallpaperBitmap != null && !wallpaperBitmap.isRecycled())
                ? wallpaperBitmap
                : rawArt;

        if (sourceForGlass != null && !sourceForGlass.isRecycled()) {
            blurredBgBitmap = ArtworkProcessor.createLiquidGlassCardBitmap(
                    sourceForGlass, 640, 220, 44f, accent, blurRadius, refraction, dispersion, tint, material,
                    offsetX, offsetY, null, 0, 0
            );
            blurredPillBgBitmap = ArtworkProcessor.createLiquidGlassCardBitmap(
                    sourceForGlass, 640, 150, 75f, accent, blurRadius, refraction, dispersion, tint, material,
                    offsetX, offsetY, null, 0, 0
            );
        } else {
            int strength = blurRadius > 14 ? 3 : (blurRadius > 6 ? 2 : 1);
            blurredBgBitmap = ArtworkProcessor.createBlurredCardBitmap(null, 640, 220, 44f, accent, strength);
            blurredPillBgBitmap = ArtworkProcessor.createBlurredCardBitmap(null, 640, 150, 75f, accent, strength);
        }

        cachedAccent = accent;
        cachedBlurRadius = blurRadius;
        cachedBackdrop = backdropMode;
        cachedRefraction = refraction;
        cachedDispersion = dispersion;
        cachedTint = tint;
        cachedMaterial = material;
        cachedOffsetX = offsetX;
        cachedOffsetY = offsetY;
    }

    public static Bitmap createSpinningVinylBitmap(Context context) {
        return ArtworkProcessor.createCircularDiscBitmap(rawArt, accentColor, vinylAngle, true);
    }

    public static long getLivePositionMs() {
        long pos = positionMs;
        if (isPlaying && lastUpdateElapsedMs > 0L) {
            pos += Math.max(0L, SystemClock.elapsedRealtime() - lastUpdateElapsedMs);
        }
        if (durationMs > 0L) {
            pos = Math.min(durationMs, pos);
        }
        return Math.max(0L, pos);
    }

    public static float getProgressFraction() {
        if (durationMs <= 0L) {
            return 0f;
        }
        return Math.max(0f, Math.min(1f, (float) getLivePositionMs() / (float) durationMs));
    }

    public static String formatTime(long ms) {
        if (ms <= 0L) {
            return "00:00";
        }
        long totalSeconds = ms / 1000L;
        long minutes = totalSeconds / 60L;
        long seconds = totalSeconds % 60L;
        return String.format(Locale.US, "%02d:%02d", minutes, seconds);
    }
}
