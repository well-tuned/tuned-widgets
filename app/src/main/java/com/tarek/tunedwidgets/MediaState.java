package com.tarek.tunedwidgets;

import android.content.Context;
import android.graphics.Bitmap;
import android.os.SystemClock;

import java.util.Locale;

public final class MediaState {

    public static volatile String title = "Tuned Widgets";
    public static volatile String artist = "Play a song in YouTube Music";
    public static volatile String activePackage = null;
    public static volatile long durationMs = 0L;
    public static volatile long positionMs = 0L;
    public static volatile long lastUpdateElapsedMs = 0L;
    public static volatile boolean isPlaying = false;
    public static volatile int extractedAccentColor = ArtworkProcessor.DEFAULT_ACCENT_COLOR;
    public static volatile int accentColor = ArtworkProcessor.DEFAULT_ACCENT_COLOR;
    public static volatile Bitmap rawArt = null;
    public static volatile Bitmap discBitmap = null;
    public static volatile Bitmap squareArtBitmap = null;
    public static volatile Bitmap blurredBgBitmap = null;
    public static volatile Bitmap blurredPillBgBitmap = null;

    private static int cachedAccent = -1;
    private static int cachedBlur = -1;

    private MediaState() {
    }

    public static void ensureBitmaps(Context context) {
        int desiredMode = AppPrefs.getAccentMode(context);
        int desiredBlur = AppPrefs.getBlurStrength(context);
        int desiredAccent = desiredMode == AppPrefs.ACCENT_AUTO ? extractedAccentColor : desiredMode;
        accentColor = desiredAccent;

        if (blurredBgBitmap != null && !blurredBgBitmap.isRecycled()
                && discBitmap != null && !discBitmap.isRecycled()
                && squareArtBitmap != null && !squareArtBitmap.isRecycled()
                && blurredPillBgBitmap != null && !blurredPillBgBitmap.isRecycled()
                && cachedAccent == desiredAccent
                && cachedBlur == desiredBlur) {
            return;
        }

        rebuildBitmaps(desiredAccent, desiredBlur);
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
        int desiredMode = AppPrefs.getAccentMode(context);
        int desiredBlur = AppPrefs.getBlurStrength(context);
        accentColor = desiredMode == AppPrefs.ACCENT_AUTO ? extractedAccentColor : desiredMode;
        rebuildBitmaps(accentColor, desiredBlur);
    }

    public static void forceRebuild(Context context) {
        int desiredMode = AppPrefs.getAccentMode(context);
        int desiredBlur = AppPrefs.getBlurStrength(context);
        accentColor = desiredMode == AppPrefs.ACCENT_AUTO ? extractedAccentColor : desiredMode;
        rebuildBitmaps(accentColor, desiredBlur);
    }

    private static void rebuildBitmaps(int accent, int blurStrength) {
        discBitmap = ArtworkProcessor.createCircularDiscBitmap(rawArt, accent);
        squareArtBitmap = ArtworkProcessor.createRoundedSquareArtBitmap(rawArt, 220, 32f, accent);
        blurredBgBitmap = ArtworkProcessor.createBlurredCardBitmap(rawArt, 640, 220, 44f, accent, blurStrength);
        blurredPillBgBitmap = ArtworkProcessor.createBlurredCardBitmap(rawArt, 640, 150, 75f, accent, blurStrength);
        cachedAccent = accent;
        cachedBlur = blurStrength;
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
