package com.tarek.tunedwidgets;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.SystemClock;
import android.util.DisplayMetrics;

import java.io.InputStream;
import java.util.Calendar;
import java.util.Locale;

public final class MediaState {

    public static final Uri WALLPAPER_PROVIDER_URI =
            Uri.parse("content://com.tarek.tunedwallpaper.provider/current_wallpaper");

    public static volatile String title = "Tuned Widgets";
    public static volatile String artist = "Play music to sync live art";
    public static volatile String activePackage = null;
    public static volatile long durationMs = 0L;
    public static volatile long positionMs = 0L;
    public static volatile long lastUpdateElapsedMs = 0L;
    public static volatile boolean isPlaying = false;
    private static volatile float vinylPausedAngle = 0f;
    private static volatile long vinylStartedAt = 0L;
    public static volatile float playbackSpeed = 1f;
    private static volatile Bitmap vinylFrameSource;
    public static volatile int extractedAccentColor = ArtworkProcessor.DEFAULT_ACCENT_COLOR;
    public static volatile int accentColor = ArtworkProcessor.DEFAULT_ACCENT_COLOR;
    public static volatile Bitmap rawArt = null;
    public static volatile Bitmap wallpaperBitmap = null;
    public static volatile Bitmap discBitmap = null;
    public static volatile Bitmap squareArtBitmap = null;
    public static volatile Bitmap blurredBgBitmap = null;
    public static volatile Bitmap blurredPillBgBitmap = null;
    public static volatile Bitmap squareGlassBgBitmap = null;
    public static volatile Bitmap analogDialBitmap = null;
    public static volatile Bitmap monthGridBitmap = null;
    public static volatile Bitmap calendarSquareGridBitmap = null;
    public static volatile Bitmap weekStripBitmap = null;
    public static volatile Bitmap glassClockHorizontalBitmap = null;
    public static volatile Bitmap glassClockVerticalBitmap = null;

    private static int cachedAccent = -1;
    private static int cachedBlurRadius = -1;
    private static int cachedBackdrop = -1;
    private static int cachedRefraction = -1;
    private static int cachedDispersion = -1;
    private static int cachedTint = -1;
    private static int cachedMaterial = -1;
    private static int cachedOffsetX = -1;
    private static int cachedOffsetY = -1;
    private static int cachedMinute = -1;
    private static int cachedHClockSize = -1;
    private static int cachedHClockSpacing = -1;
    private static int cachedVClockSize = -1;
    private static int cachedVClockGap = -1;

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

        int currentMinute = Calendar.getInstance().get(Calendar.MINUTE);
        int hClockSize = AppPrefs.getHClockSize(context);
        int hClockSpacing = AppPrefs.getHClockSpacing(context);
        int vClockSize = AppPrefs.getVClockSize(context);
        int vClockGap = AppPrefs.getVClockGap(context);
        if (blurredBgBitmap != null && !blurredBgBitmap.isRecycled()
                && discBitmap != null && !discBitmap.isRecycled()
                && squareArtBitmap != null && !squareArtBitmap.isRecycled()
                && blurredPillBgBitmap != null && !blurredPillBgBitmap.isRecycled()
                && squareGlassBgBitmap != null && !squareGlassBgBitmap.isRecycled()
                && analogDialBitmap != null && !analogDialBitmap.isRecycled()
                && monthGridBitmap != null && !monthGridBitmap.isRecycled()
                && calendarSquareGridBitmap != null && !calendarSquareGridBitmap.isRecycled()
                && weekStripBitmap != null && !weekStripBitmap.isRecycled()
                && glassClockHorizontalBitmap != null && !glassClockHorizontalBitmap.isRecycled()
                && glassClockVerticalBitmap != null && !glassClockVerticalBitmap.isRecycled()
                && cachedAccent == desiredAccent
                && cachedBlurRadius == blurRadius
                && cachedBackdrop == backdrop
                && cachedRefraction == refraction
                && cachedDispersion == dispersion
                && cachedTint == tint
                && cachedMaterial == material
                && cachedOffsetX == offsetX
                && cachedOffsetY == offsetY
                && cachedMinute == currentMinute
                && cachedHClockSize == hClockSize
                && cachedHClockSpacing == hClockSpacing
                && cachedVClockSize == vClockSize
                && cachedVClockGap == vClockGap) {
            return;
        }

        rebuildBitmaps(context, desiredAccent, blurRadius, backdrop, refraction, dispersion, tint, material, offsetX, offsetY);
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
        rebuildBitmaps(context, accentColor, blurRadius, backdrop, refraction, dispersion, tint, material, offsetX, offsetY);
    }

    /**
     * Builds an aligned Liquid Glass card bitmap for any widget style (Music, Time, or Calendar).
     */
    public static Bitmap buildWidgetGlassBackground(Context context, int style, int outW, int outH, float corner) {
        ensureBitmaps(context);
        if (AppPrefs.getBackdropMode(context) == AppPrefs.BACKDROP_LIQUID_GLASS && SwipeGlass.draws(style)) {
            // The companion live wallpaper draws this panel in real time during launcher swipes.
            return Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888);
        }
        if (AppPrefs.getBackdropMode(context) == AppPrefs.BACKDROP_LIQUID_GLASS
                && wallpaperBitmap != null
                && !wallpaperBitmap.isRecycled()) {
            DisplayMetrics dm = context.getResources().getDisplayMetrics();
            int[] autoBounds = AppPrefs.getStyleBounds(context, style);
            int[] cardBounds = AppPrefs.getStyleBounds(context, style + 100);
            if (cardBounds != null) autoBounds = null;
            if (autoBounds != null && autoBounds.length == 4) {
                int pad4 = Math.round(4f * dm.density);
                int left = autoBounds[0] + pad4;
                int top = autoBounds[1] + pad4;
                int right = autoBounds[2] - pad4;
                int bottom = autoBounds[3] - pad4;
                if (style == AppPrefs.STYLE_VINYL_DISC) {
                    left += Math.round(46f * dm.density);
                    int cardH = Math.round(88f * dm.density);
                    int centerY = (top + bottom) / 2;
                    top = centerY - cardH / 2;
                    bottom = centerY + cardH / 2;
                }
                cardBounds = new int[]{left, top, right, bottom};
            }
            if (cardBounds == null) {
                int width = Math.round(dm.widthPixels * 0.9f);
                int height = Math.min(dm.heightPixels, width * outH / outW);
                int x = (dm.widthPixels - width) * AppPrefs.getWallpaperOffsetX(context) / 100;
                int y = (dm.heightPixels - height) * AppPrefs.getWallpaperOffsetY(context) / 100;
                cardBounds = new int[]{x, y, x + width, y + height};
            }
            return ArtworkProcessor.createLiquidGlassCardBitmap(
                    wallpaperBitmap,
                    outW,
                    outH,
                    corner,
                    accentColor,
                    AppPrefs.getBlurRadius(context),
                    AppPrefs.getGlassRefraction(context),
                    AppPrefs.getGlassDispersion(context),
                    AppPrefs.getGlassTint(context),
                    AppPrefs.getGlassMaterial(context),
                    50,
                    50,
                    cardBounds,
                    dm.widthPixels,
                    dm.heightPixels, context
            );
        }

        // Fallback: blurred album art for music, or pure neutral iOS frosted glass for Time/Calendar
        if (style == AppPrefs.STYLE_VINYL_DISC || style == AppPrefs.STYLE_WIDE_GLASS) {
            return blurredBgBitmap;
        }
        if (style == AppPrefs.STYLE_MINIMAL_PILL || style == AppPrefs.STYLE_VINYL_BAR) {
            return blurredPillBgBitmap;
        }
        return ArtworkProcessor.createPureIosGlassCardBitmap(
                outW, outH, corner, AppPrefs.getGlassTint(context), AppPrefs.getGlassMaterial(context)
        );
    }

    /** Local fallback: render real glass into the glyphs, never a rectangular card. */
    public static Bitmap buildGlassClockBitmap(Context context, int style, int outW, int outH, String[] lines) {
        ensureBitmaps(context);
        boolean vertical = style == TunedGlassWidgets.CLOCK_GLASS_VERTICAL;
        Bitmap photo = AppPrefs.getBackdropMode(context) == AppPrefs.BACKDROP_LIQUID_GLASS ? wallpaperBitmap : null;
        DisplayMetrics dm = context.getResources().getDisplayMetrics();
        int[] bounds = AppPrefs.getStyleBounds(context, style + 100);
        // The widget's glyph image uses fitCenter; sample the same sub-rectangle.
        if (bounds != null && bounds[2] > bounds[0] && bounds[3] > bounds[1]) {
            float scale = Math.min((bounds[2]-bounds[0])/(float)outW, (bounds[3]-bounds[1])/(float)outH);
            int cx = (bounds[0]+bounds[2])/2, cy = (bounds[1]+bounds[3])/2;
            int w = Math.max(1, Math.round(outW*scale)), h = Math.max(1, Math.round(outH*scale));
            bounds = new int[]{cx-w/2, cy-h/2, cx-w/2+w, cy-h/2+h};
        }
        return ArtworkProcessor.createLiquidGlassClockBitmap(photo, outW, outH, lines,
                AppPrefs.getBlurRadius(context), AppPrefs.getGlassRefraction(context),
                AppPrefs.getGlassDispersion(context), AppPrefs.getGlassTint(context),
                AppPrefs.getGlassMaterial(context), accentColor, bounds, dm.widthPixels, dm.heightPixels,
                AppPrefs.getWallpaperOffsetX(context), AppPrefs.getWallpaperOffsetY(context),
                vertical ? AppPrefs.getVClockFont(context) : AppPrefs.VCLOCK_FONT_SANS_BLACK,
                vertical ? AppPrefs.getVClockStyle(context) : AppPrefs.VCLOCK_STYLE_GLASS,
                vertical ? AppPrefs.getVClockSize(context) : AppPrefs.getHClockSize(context),
                vertical ? AppPrefs.getVClockGap(context) : AppPrefs.getHClockSpacing(context));
    }

    private static void rebuildBitmaps(
            Context context,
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
        Bitmap vinyl = ArtworkProcessor.createCircularDiscBitmap(rawArt, accent, 0f, true);
        vinylFrameSource = Bitmap.createScaledBitmap(vinyl, 192, 192, true);
        if (vinylFrameSource != vinyl) vinyl.recycle();
        squareArtBitmap = ArtworkProcessor.createRoundedSquareArtBitmap(rawArt, 220, 34f, accent);
        analogDialBitmap = ArtworkProcessor.createAnalogDialBitmap(360, accent);
        monthGridBitmap = ArtworkProcessor.createCalendarMonthGridBitmap(460, 260, accent);
        calendarSquareGridBitmap = ArtworkProcessor.createCalendarMonthGridBitmap(320, 260, accent, Calendar.SATURDAY, true);
        weekStripBitmap = ArtworkProcessor.createCalendarWeekStripBitmap(620, 140, accent);

        boolean hasWallpaper = (backdropMode == AppPrefs.BACKDROP_LIQUID_GLASS
                && wallpaperBitmap != null && !wallpaperBitmap.isRecycled());

        if (hasWallpaper) {
            blurredBgBitmap = ArtworkProcessor.createLiquidGlassCardBitmap(
                    wallpaperBitmap, 640, 220, 48f, accent, blurRadius, refraction, dispersion, tint, material,
                    offsetX, offsetY, null, 0, 0, context
            );
            blurredPillBgBitmap = ArtworkProcessor.createLiquidGlassCardBitmap(
                    wallpaperBitmap, 640, 150, 75f, accent, blurRadius, refraction, dispersion, tint, material,
                    offsetX, offsetY, null, 0, 0, context
            );
            squareGlassBgBitmap = ArtworkProcessor.createLiquidGlassCardBitmap(
                    wallpaperBitmap, 320, 320, 68f, accent, blurRadius, refraction, dispersion, tint, material,
                    offsetX, offsetY, null, 0, 0, context
            );
        } else if (rawArt != null && !rawArt.isRecycled() && backdropMode == AppPrefs.BACKDROP_ALBUM) {
            int strength = blurRadius > 14 ? 3 : (blurRadius > 6 ? 2 : 1);
            blurredBgBitmap = ArtworkProcessor.createBlurredCardBitmap(rawArt, 640, 220, 48f, accent, strength);
            blurredPillBgBitmap = ArtworkProcessor.createBlurredCardBitmap(rawArt, 640, 150, 75f, accent, strength);
            squareGlassBgBitmap = ArtworkProcessor.createPureIosGlassCardBitmap(320, 320, 68f, tint, material);
        } else {
            // Pure neutral iOS frosted glass when no wallpaper or art is available
            blurredBgBitmap = ArtworkProcessor.createPureIosGlassCardBitmap(640, 220, 48f, tint, material);
            blurredPillBgBitmap = ArtworkProcessor.createPureIosGlassCardBitmap(640, 150, 75f, tint, material);
            squareGlassBgBitmap = ArtworkProcessor.createPureIosGlassCardBitmap(320, 320, 68f, tint, material);
        }

        Calendar now = Calendar.getInstance();
        Bitmap clockWallpaper = hasWallpaper ? wallpaperBitmap : null;
        int hClockSize = AppPrefs.getHClockSize(context);
        int hClockSpacing = AppPrefs.getHClockSpacing(context);
        int vClockSize = AppPrefs.getVClockSize(context);
        int vClockGap = AppPrefs.getVClockGap(context);
        glassClockHorizontalBitmap = ArtworkProcessor.createLiquidGlassClockBitmap(
                clockWallpaper,
                640,
                240,
                TunedGlassWidgets.getClockLines(context, now, false),
                blurRadius,
                refraction,
                dispersion,
                tint,
                material,
                accent,
                null,
                0,
                0,
                offsetX,
                offsetY,
                AppPrefs.VCLOCK_FONT_SANS_BLACK,
                AppPrefs.VCLOCK_STYLE_GLASS,
                hClockSize,
                hClockSpacing
        );
        glassClockVerticalBitmap = ArtworkProcessor.createLiquidGlassClockBitmap(
                clockWallpaper,
                480,
                480,
                TunedGlassWidgets.getClockLines(context, now, true),
                blurRadius,
                refraction,
                dispersion,
                tint,
                material,
                accent,
                null,
                0,
                0,
                offsetX,
                offsetY,
                AppPrefs.getVClockFont(context),
                AppPrefs.getVClockStyle(context),
                vClockSize,
                vClockGap
        );

        cachedAccent = accent;
        cachedBlurRadius = blurRadius;
        cachedBackdrop = backdropMode;
        cachedRefraction = refraction;
        cachedDispersion = dispersion;
        cachedTint = tint;
        cachedMaterial = material;
        cachedOffsetX = offsetX;
        cachedOffsetY = offsetY;
        cachedMinute = now.get(Calendar.MINUTE);
        cachedHClockSize = hClockSize;
        cachedHClockSpacing = hClockSpacing;
        cachedVClockSize = vClockSize;
        cachedVClockGap = vClockGap;
    }

    /** A monotonic animation clock, independent of frame delivery and track seeks. */
    public static float getVinylAngle() {
        long startedAt = vinylStartedAt;
        long elapsed = startedAt == 0L ? 0L : Math.max(0L, SystemClock.elapsedRealtime() - startedAt);
        return (vinylPausedAngle + elapsed * 0.018f) % 360f;
    }

    public static void setPlaying(boolean playing) {
        if (playing == isPlaying) return;
        if (playing) {
            vinylStartedAt = SystemClock.elapsedRealtime();
        } else {
            vinylPausedAngle = getVinylAngle();
            vinylStartedAt = 0L;
        }
        isPlaying = playing;
    }

    public static Bitmap createSpinningVinylBitmap(Context context) {
        Bitmap source = vinylFrameSource;
        if (source == null || source.isRecycled()) {
            return ArtworkProcessor.createCircularDiscBitmap(rawArt, accentColor, getVinylAngle(), true);
        }
        Bitmap frame = Bitmap.createBitmap(source.getWidth(), source.getHeight(), Bitmap.Config.ARGB_8888);
        android.graphics.Canvas canvas = new android.graphics.Canvas(frame);
        canvas.rotate(getVinylAngle(), frame.getWidth() / 2f, frame.getHeight() / 2f);
        canvas.drawBitmap(source, 0f, 0f,
                new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG | android.graphics.Paint.FILTER_BITMAP_FLAG));
        return frame;
    }

    static Bitmap getVinylFrameSource() {
        return vinylFrameSource;
    }

    public static long getLivePositionMs() {
        long pos = positionMs;
        if (isPlaying && lastUpdateElapsedMs > 0L) {
            pos += (long) (Math.max(0L, SystemClock.elapsedRealtime() - lastUpdateElapsedMs) * playbackSpeed);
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
