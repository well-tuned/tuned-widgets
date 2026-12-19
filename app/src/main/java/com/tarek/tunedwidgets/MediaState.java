package com.tarek.tunedwidgets;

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
    public static volatile int accentColor = ArtworkProcessor.DEFAULT_ACCENT_COLOR;
    public static volatile Bitmap rawArt = null;
    public static volatile Bitmap discBitmap = null;
    public static volatile Bitmap blurredBgBitmap = null;

    private MediaState() {
    }

    public static void ensureDefaultBitmaps() {
        if (discBitmap == null || discBitmap.isRecycled()) {
            discBitmap = ArtworkProcessor.createCircularDiscBitmap(null, accentColor);
        }
        if (blurredBgBitmap == null || blurredBgBitmap.isRecycled()) {
            blurredBgBitmap = ArtworkProcessor.createBlurredCardBitmap(null);
        }
    }

    public static void updateArtwork(Bitmap art) {
        if (art == null || art.isRecycled()) {
            return;
        }
        if (rawArt != null && !rawArt.isRecycled() && art.sameAs(rawArt)) {
            return;
        }
        rawArt = art;
        accentColor = ArtworkProcessor.extractAccentColor(art);
        discBitmap = ArtworkProcessor.createCircularDiscBitmap(art, accentColor);
        blurredBgBitmap = ArtworkProcessor.createBlurredCardBitmap(art);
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
