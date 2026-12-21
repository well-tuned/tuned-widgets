package com.tarek.tunedwidgets;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;

import java.util.Calendar;
import java.util.Locale;

public final class ArtworkProcessor {

    public static final int DEFAULT_ACCENT_COLOR = 0xFFFFFFFF;

    private ArtworkProcessor() {
    }

    public static int extractAccentColor(Bitmap bitmap) {
        if (bitmap == null || bitmap.isRecycled()) {
            return DEFAULT_ACCENT_COLOR;
        }
        Bitmap sample = Bitmap.createScaledBitmap(bitmap, 18, 18, true);
        float bestScore = -1f;
        int bestColor = DEFAULT_ACCENT_COLOR;
        float[] hsv = new float[3];

        for (int y = 0; y < 18; y++) {
            for (int x = 0; x < 18; x++) {
                int pixel = sample.getPixel(x, y);
                Color.colorToHSV(pixel, hsv);
                if (hsv[2] < 0.28f || hsv[1] < 0.18f) {
                    continue;
                }
                float score = hsv[1] * 0.65f + hsv[2] * 0.35f;
                if (score > bestScore) {
                    bestScore = score;
                    hsv[2] = Math.max(0.88f, hsv[2]);
                    hsv[1] = Math.min(0.82f, Math.max(0.28f, hsv[1]));
                    bestColor = Color.HSVToColor(hsv);
                }
            }
        }
        sample.recycle();
        return bestColor;
    }

    public static Bitmap createCircularDiscBitmap(Bitmap source, int borderColor) {
        return createCircularDiscBitmap(source, borderColor, 0f, false);
    }

    /**
     * Pre-renders ONLY the rotating circular artwork/grooved vinyl layer once per track.
     */
    public static Bitmap createVinylBaseLayer(Bitmap source, int size) {
        Bitmap output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(output);
        float radius = size / 2f;
        float strokeWidth = Math.max(4f, size * (7f / 320f));

        if (source != null && !source.isRecycled()) {
            Bitmap scaled = centerCropSquare(source, size);
            Paint imagePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            imagePaint.setShader(new BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
            canvas.drawCircle(radius, radius, radius - strokeWidth / 2f, imagePaint);
            if (scaled != source) {
                scaled.recycle();
            }
        } else {
            // Neutral smoked-glass vinyl record with subtle asymmetric groove notches so spinning reads clearly
            Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            bgPaint.setShader(new RadialGradient(
                    radius * 0.72f, radius * 0.64f, radius * 1.15f,
                    new int[]{0xFF3A3E46, 0xFF1A1C21, 0xFF0E0F12},
                    new float[]{0f, 0.55f, 1f},
                    Shader.TileMode.CLAMP
            ));
            canvas.drawCircle(radius, radius, radius - strokeWidth / 2f, bgPaint);

            Paint groovePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            groovePaint.setStyle(Paint.Style.STROKE);
            groovePaint.setStrokeWidth(Math.max(1.2f, size * (2f / 320f)));
            groovePaint.setColor(0x28FFFFFF);
            canvas.drawCircle(radius, radius, radius * 0.80f, groovePaint);
            canvas.drawCircle(radius, radius, radius * 0.67f, groovePaint);
            canvas.drawCircle(radius, radius, radius * 0.54f, groovePaint);
            canvas.drawCircle(radius, radius, radius * 0.41f, groovePaint);

            Paint sheen = new Paint(Paint.ANTI_ALIAS_FLAG);
            sheen.setShader(new LinearGradient(
                    0f, 0f, size, size,
                    new int[]{0x30FFFFFF, 0x00FFFFFF, 0x1AFFFFFF},
                    new float[]{0f, 0.48f, 1f},
                    Shader.TileMode.CLAMP
            ));
            canvas.drawCircle(radius, radius, radius - strokeWidth / 2f, sheen);
        }
        return output;
    }

    /**
     * Pre-renders the stationary center vinyl hole, accent ring, glass sheen, and crisp outer frosted rim.
     */
    public static Bitmap createVinylOverlayLayer(int size, int borderColor, boolean showVinylHole) {
        Bitmap output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(output);
        float radius = size / 2f;
        float strokeWidth = Math.max(4f, size * (7f / 320f));
        float s = size / 320f;

        // Subtle stationary light reflection locked to top-left source while the disc spins underneath
        Paint topSheen = new Paint(Paint.ANTI_ALIAS_FLAG);
        topSheen.setShader(new LinearGradient(
                0f, 0f, size, size,
                new int[]{0x22FFFFFF, 0x00FFFFFF, 0x10FFFFFF},
                new float[]{0f, 0.46f, 1f},
                Shader.TileMode.CLAMP
        ));
        canvas.drawCircle(radius, radius, radius - strokeWidth / 2f, topSheen);

        if (showVinylHole) {
            Paint outerRing = new Paint(Paint.ANTI_ALIAS_FLAG);
            outerRing.setColor(0x55000000);
            canvas.drawCircle(radius, radius, 26f * s, outerRing);

            Paint glassRing = new Paint(Paint.ANTI_ALIAS_FLAG);
            glassRing.setStyle(Paint.Style.STROKE);
            glassRing.setStrokeWidth(Math.max(1.5f, 2.5f * s));
            glassRing.setColor(withAlpha(borderColor, 0xCC));
            canvas.drawCircle(radius, radius, 21f * s, glassRing);

            Paint holePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            holePaint.setColor(0xFF0D0E12);
            canvas.drawCircle(radius, radius, 11f * s, holePaint);
        }

        // Crisp iOS frosted glass rim ring
        Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(strokeWidth);
        borderPaint.setShader(new LinearGradient(
                0f, 0f, size, size,
                new int[]{0xCCFFFFFF, 0x45FFFFFF, 0x88E6ECF5},
                new float[]{0f, 0.52f, 1f},
                Shader.TileMode.CLAMP
        ));
        canvas.drawCircle(radius, radius, radius - strokeWidth / 2f, borderPaint);
        return output;
    }

    public static Bitmap createCircularDiscBitmap(Bitmap source, int borderColor, float rotationDegrees, boolean showVinylHole) {
        int size = 320;
        Bitmap base = createVinylBaseLayer(source, size);
        Bitmap overlay = createVinylOverlayLayer(size, borderColor, showVinylHole);
        Bitmap output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(output);
        float radius = size / 2f;
        Paint filterPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

        canvas.save();
        if (rotationDegrees != 0f) {
            canvas.rotate(rotationDegrees, radius, radius);
        }
        canvas.drawBitmap(base, 0f, 0f, filterPaint);
        canvas.restore();
        canvas.drawBitmap(overlay, 0f, 0f, null);

        base.recycle();
        overlay.recycle();
        return output;
    }

    public static Bitmap createRoundedSquareArtBitmap(Bitmap source, int size, float cornerRadius, int accentColor) {
        Bitmap output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(output);
        RectF rect = new RectF(1.5f, 1.5f, size - 1.5f, size - 1.5f);

        if (source != null && !source.isRecycled()) {
            Bitmap scaled = centerCropSquare(source, size);
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setShader(new BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
            canvas.drawRoundRect(rect, cornerRadius, cornerRadius, paint);
            if (scaled != source) {
                scaled.recycle();
            }
        } else {
            // Neutral smoked-glass album art placeholder with subtle light sweep
            Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
            bg.setShader(new LinearGradient(
                    0f, 0f, size, size,
                    new int[]{0x4DFFFFFF, 0x18FFFFFF, 0x28D4DCE8},
                    new float[]{0f, 0.55f, 1f},
                    Shader.TileMode.CLAMP
            ));
            canvas.drawRoundRect(rect, cornerRadius, cornerRadius, bg);

            // Minimal centered glass note emblem
            Paint notePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            notePaint.setColor(0xDDFFFFFF);
            float cx = size * 0.5f;
            float cy = size * 0.5f;
            canvas.drawCircle(cx - 12f, cy + 16f, 14f, notePaint);
            canvas.drawCircle(cx + 22f, cy + 8f, 14f, notePaint);
            notePaint.setStrokeWidth(7f);
            notePaint.setStrokeCap(Paint.Cap.ROUND);
            canvas.drawLine(cx + 1f, cy + 14f, cx + 1f, cy - 30f, notePaint);
            canvas.drawLine(cx + 35f, cy + 6f, cx + 35f, cy - 38f, notePaint);
            canvas.drawLine(cx + 1f, cy - 30f, cx + 35f, cy - 38f, notePaint);
        }

        // Hairline specular rim
        Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
        rim.setStyle(Paint.Style.STROKE);
        rim.setStrokeWidth(2.5f);
        rim.setShader(new LinearGradient(
                0f, 0f, size, size,
                0x88FFFFFF, 0x28FFFFFF,
                Shader.TileMode.CLAMP
        ));
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, rim);
        return output;
    }

    /**
     * Produces a true neutral iOS-style frosted Liquid Glass pane (no purple/pink cast).
     */
    public static Bitmap createPureIosGlassCardBitmap(
            int outW,
            int outH,
            float cornerRadius,
            int tintPercent,
            int materialMode
    ) {
        Bitmap output = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(output);
        float inset = 1.5f;
        RectF rect = new RectF(inset, inset, outW - inset, outH - inset);

        float tintFrac = Math.max(0f, Math.min(1f, tintPercent / 100f));
        int topAlpha = materialMode == AppPrefs.MATERIAL_REGULAR
                ? Math.round(58 + tintFrac * 44)
                : Math.round(34 + tintFrac * 26);
        int midAlpha = materialMode == AppPrefs.MATERIAL_REGULAR
                ? Math.round(28 + tintFrac * 30)
                : Math.round(14 + tintFrac * 18);
        int botAlpha = materialMode == AppPrefs.MATERIAL_REGULAR
                ? Math.round(42 + tintFrac * 36)
                : Math.round(24 + tintFrac * 22);

        // Soft neutral dark backing for crisp contrast over any wallpaper
        Paint baseScrim = new Paint(Paint.ANTI_ALIAS_FLAG);
        int baseAlpha = materialMode == AppPrefs.MATERIAL_REGULAR ? 0x4A : 0x26;
        baseScrim.setColor((baseAlpha << 24) | 0x0E1014);
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, baseScrim);

        // Multi-stop translucent frosted glass body (pure white/silver — zero purple)
        Paint glassBody = new Paint(Paint.ANTI_ALIAS_FLAG);
        glassBody.setShader(new LinearGradient(
                0f, 0f, outW * 0.35f, outH,
                new int[]{
                        (topAlpha << 24) | 0xFFFFFF,
                        (midAlpha << 24) | 0xF2F5FA,
                        (botAlpha << 24) | 0xE6ECF5
                },
                new float[]{0f, 0.52f, 1f},
                Shader.TileMode.CLAMP
        ));
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, glassBody);

        // Soft radial top-left ambient caustic glow
        Paint topGlow = new Paint(Paint.ANTI_ALIAS_FLAG);
        topGlow.setShader(new RadialGradient(
                outW * 0.18f, outH * 0.08f, Math.max(outW, outH) * 0.65f,
                new int[]{0x2EFFFFFF, 0x00FFFFFF},
                new float[]{0f, 1f},
                Shader.TileMode.CLAMP
        ));
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, topGlow);

        // Crisp subtle top sheen band
        Paint sheen = new Paint(Paint.ANTI_ALIAS_FLAG);
        sheen.setShader(new LinearGradient(
                0f, inset, 0f, outH * 0.44f,
                0x28FFFFFF, 0x00FFFFFF,
                Shader.TileMode.CLAMP
        ));
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, sheen);

        // Outer hairline dark depth border (iOS lens thickness cue)
        Paint outerContour = new Paint(Paint.ANTI_ALIAS_FLAG);
        outerContour.setStyle(Paint.Style.STROKE);
        outerContour.setStrokeWidth(1.5f);
        outerContour.setColor(0x38000000);
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, outerContour);

        // Directional Fresnel specular glass rim (bright top-left, soft bounce bottom-right)
        RectF rimRect = new RectF(inset + 1f, inset + 1f, outW - inset - 1f, outH - inset - 1f);
        Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        rimPaint.setStyle(Paint.Style.STROKE);
        rimPaint.setStrokeWidth(2.6f);
        rimPaint.setShader(new LinearGradient(
                0f, 0f, outW, outH,
                new int[]{0xD8FFFFFF, 0x38FFFFFF, 0x22FFFFFF, 0x7AFFFFFF},
                new float[]{0f, 0.34f, 0.68f, 1f},
                Shader.TileMode.CLAMP
        ));
        canvas.drawRoundRect(rimRect, Math.max(1f, cornerRadius - 1f), Math.max(1f, cornerRadius - 1f), rimPaint);

        return output;
    }

    /**
     * Produces a deeply blurred album-art card background overlaid with neutral iOS frosted glass depth.
     */
    public static Bitmap createBlurredCardBitmap(Bitmap source, int outW, int outH, float cornerRadius, int accentColor, int blurStrength) {
        if (source == null || source.isRecycled()) {
            return createPureIosGlassCardBitmap(outW, outH, cornerRadius, 24, AppPrefs.MATERIAL_CLEAR);
        }

        Bitmap output = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(output);
        RectF rect = new RectF(1f, 1f, outW - 1f, outH - 1f);

        int smallW = blurStrength >= 3 ? 28 : (blurStrength == 2 ? 40 : 56);
        int smallH = Math.max(12, Math.round(smallW * ((float) outH / (float) outW)));
        int radius = blurStrength >= 3 ? 10 : (blurStrength == 2 ? 7 : 4);

        Bitmap small = Bitmap.createScaledBitmap(source, smallW, smallH, true);
        Bitmap blurred = fastBoxBlur(small, radius, 3);
        small.recycle();

        Bitmap scaledBlur = Bitmap.createScaledBitmap(blurred, outW, outH, true);
        blurred.recycle();

        // Preserve album art vibrancy slightly without adding a purple cast
        ColorMatrix cm = new ColorMatrix();
        cm.setSaturation(1.22f);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColorFilter(new ColorMatrixColorFilter(cm));
        paint.setShader(new BitmapShader(scaledBlur, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, paint);
        scaledBlur.recycle();

        // Neutral frosted glass scrim (dark smoke + subtle white sheen)
        Paint scrimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        scrimPaint.setShader(new LinearGradient(
                0f, 0f, outW, outH,
                0x36FFFFFF, 0x550C0E12,
                Shader.TileMode.CLAMP
        ));
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, scrimPaint);

        // Top highlight sheen
        Paint highlightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        highlightPaint.setShader(new LinearGradient(
                0f, 0f, 0f, outH * 0.45f,
                0x2CFFFFFF, 0x00FFFFFF,
                Shader.TileMode.CLAMP
        ));
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, highlightPaint);

        // Directional iOS specular glass rim
        Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        rimPaint.setStyle(Paint.Style.STROKE);
        rimPaint.setStrokeWidth(2.4f);
        rimPaint.setShader(new LinearGradient(
                0f, 0f, outW, outH,
                new int[]{0xD0FFFFFF, 0x35FFFFFF, 0x20FFFFFF, 0x70FFFFFF},
                new float[]{0f, 0.35f, 0.70f, 1f},
                Shader.TileMode.CLAMP
        ));
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, rimPaint);

        return output;
    }

    public static Bitmap createLiquidGlassCardBitmap(
            Bitmap wallpaper,
            int outW,
            int outH,
            float cornerRadius,
            int accentColor,
            int blurRadius,
            int refractionPercent,
            int dispersionPercent,
            int tintPercent,
            int materialMode,
            float offsetXPercent,
            float offsetYPercent,
            int[] screenBounds,
            int screenW,
            int screenH,
            android.content.Context context
    ) {
        if (wallpaper == null || wallpaper.isRecycled()) {
            return createPureIosGlassCardBitmap(outW, outH, cornerRadius, tintPercent, materialMode);
        }

        int srcW = wallpaper.getWidth();
        int srcH = wallpaper.getHeight();
        int cropX, cropY, cropW, cropH;

        if (screenW > 0 && screenH > 0) {
            float scale = Math.max((float) screenW / srcW, (float) screenH / srcH);
            int visW = Math.round(screenW / scale);
            int visH = Math.round(screenH / scale);
            int visX = Math.round((srcW - visW) * offsetXPercent / 100f);
            int visY = Math.round((srcH - visH) * offsetYPercent / 100f);

            if (screenBounds != null && screenBounds.length == 4) {
                float scaleX = (float) visW / (float) screenW;
                float scaleY = (float) visH / (float) screenH;
                cropX = visX + Math.round(screenBounds[0] * scaleX);
                cropY = visY + Math.round(screenBounds[1] * scaleY);
                cropW = Math.max(10, Math.round((screenBounds[2] - screenBounds[0]) * scaleX));
                cropH = Math.max(10, Math.round((screenBounds[3] - screenBounds[1]) * scaleY));
            } else {
                cropW = Math.max(10, Math.min(visW, Math.round(visW * 0.90f)));
                cropH = Math.max(10, Math.min(visH, Math.round(cropW * ((float) outH / (float) outW))));
                int maxX = Math.max(0, visW - cropW);
                int maxY = Math.max(0, visH - cropH);
                cropX = visX + Math.round(maxX * (Math.max(0, Math.min(100, offsetXPercent)) / 100f));
                cropY = visY + Math.round(maxY * (Math.max(0, Math.min(100, offsetYPercent)) / 100f));
            }
        } else {
            cropW = Math.max(10, Math.min(srcW, Math.round(srcW * 0.90f)));
            cropH = Math.max(10, Math.min(srcH, Math.round(cropW * ((float) outH / (float) outW))));
            int maxX = Math.max(0, srcW - cropW);
            int maxY = Math.max(0, srcH - cropH);
            cropX = Math.round(maxX * (Math.max(0, Math.min(100, offsetXPercent)) / 100f));
            cropY = Math.round(maxY * (Math.max(0, Math.min(100, offsetYPercent)) / 100f));
        }

        cropX = Math.max(0, Math.min(srcW - 10, cropX));
        cropY = Math.max(0, Math.min(srcH - 10, cropY));
        cropW = Math.max(10, Math.min(srcW - cropX, cropW));
        cropH = Math.max(10, Math.min(srcH - cropY, cropH));
        Bitmap band = Bitmap.createBitmap(wallpaper, cropX, cropY, cropW, cropH);

        int optW = Math.max(160, outW / 2);
        int optH = Math.max(80, outH / 2);
        float optCorner = Math.min(cornerRadius / 2f, Math.min(optW, optH) * 0.5f);

        Bitmap baseScaled = Bitmap.createScaledBitmap(band, optW, optH, true);
        if (baseScaled == wallpaper) baseScaled = wallpaper.copy(Bitmap.Config.ARGB_8888, false);
        if (band != wallpaper && band != baseScaled) {
            band.recycle();
        }

        Bitmap blurredSrc;
        if (blurRadius <= 0) {
            blurredSrc = baseScaled;
        } else {
            float downFactor = 1f + (blurRadius / 5.5f);
            int smallW = Math.max(16, Math.round(optW / downFactor));
            int smallH = Math.max(8, Math.round(optH / downFactor));
            int boxR = Math.max(1, Math.min(10, Math.round(blurRadius / 2.4f)));
            Bitmap small = Bitmap.createScaledBitmap(baseScaled, smallW, smallH, true);
            baseScaled.recycle();
            Bitmap blurSmall = fastBoxBlur(small, boxR, 3);
            small.recycle();
            blurredSrc = Bitmap.createScaledBitmap(blurSmall, optW, optH, true);
            blurSmall.recycle();
        }

        int[] srcPixels = new int[optW * optH];
        blurredSrc.getPixels(srcPixels, 0, optW, 0, 0, optW, optH);
        blurredSrc.recycle();

        // Measure average backdrop luminance for adaptive neutral frosting.
        double lumSum = 0;
        int step = Math.max(1, srcPixels.length / 400);
        int samples = 0;
        for (int i = 0; i < srcPixels.length; i += step) {
            int p = srcPixels[i];
            lumSum += 0.2126 * ((p >> 16) & 0xFF) + 0.7152 * ((p >> 8) & 0xFF) + 0.0722 * (p & 0xFF);
            samples++;
        }
        float avgLum = (float) (lumSum / Math.max(1, samples)) / 255f;

        float refractionStrength = (refractionPercent / 100f) * 20f;
        float dispersionStrength = (dispersionPercent / 100f) * 3.8f;
        float tintAlpha = (tintPercent / 100f) * (materialMode == AppPrefs.MATERIAL_REGULAR ? 0.50f : 0.22f);
        // Slightly restrained saturation for clean neutral iOS optical glass
        android.content.SharedPreferences optics = AppPrefs.prefs(context);
        float contrast = optics.getInt("contrast", 100) / 100f;
        float rimStrength = optics.getInt("rim", 85) / 100f;
        double angle = Math.toRadians(optics.getInt("angle", 45));
        float soft = optics.getInt("glow", 24) / 100f;
        float spread = 1 + optics.getInt("width", 30) * .15f;
        float lightX = (float) Math.cos(angle), lightY = (float) Math.sin(angle);
        float saturation = optics.getInt("saturation", 120) / 100f;

        // Pure neutral iOS tint — never purple or magenta
        int tintR, tintG, tintB;
        if (materialMode == AppPrefs.MATERIAL_REGULAR) {
            if (avgLum > 0.52f) {
                tintR = 248; tintG = 250; tintB = 252;
            } else {
                tintR = 232; tintG = 236; tintB = 242;
                tintAlpha *= 0.42f;
            }
        } else {
            // Clear mode: delicate crystal white veil over neutral dark contrast
            tintR = 250; tintG = 252; tintB = 255;
            tintAlpha *= 0.55f;
        }
        // Subtle neutral dark scrim only when backdrop is super bright so white text always reads cleanly
        float contrastDim = avgLum > 0.62f ? (avgLum - 0.62f) * 0.42f : 0.06f;

        int[] dstPixels = new int[optW * optH];
        float halfW = optW * 0.5f;
        float halfH = optH * 0.5f;
        contrastDim = Math.min(0.85f, contrastDim + optics.getInt("shade", 8) / 100f);
        float bevelWidth = Math.max(2f, Math.min(optW, optH) * optics.getInt("lens", 28) / 100f);


        for (int y = 0; y < optH; y++) {
            float py = y - halfH + 0.5f;
            for (int x = 0; x < optW; x++) {
                float px = x - halfW + 0.5f;

                float qx = Math.abs(px) - (halfW - optCorner);
                float qy = Math.abs(py) - (halfH - optCorner);
                float mx = Math.max(qx, 0f);
                float my = Math.max(qy, 0f);
                float outside = (float) Math.sqrt(mx * mx + my * my);
                float inside = Math.min(Math.max(qx, qy), 0f);
                float sdf = outside + inside - optCorner;

                if (sdf > 1.0f) {
                    dstPixels[y * optW + x] = 0x00000000;
                    continue;
                }
                float alphaMask = sdf <= -1.0f ? 1f : clamp01(0.5f - sdf * 0.5f);

                float nx, ny;
                if (outside > 0.001f) {
                    nx = (mx / outside) * (px < 0 ? -1f : 1f);
                    ny = (my / outside) * (py < 0 ? -1f : 1f);
                } else if (qx > qy) {
                    nx = px < 0 ? -1f : 1f;
                    ny = 0f;
                } else {
                    nx = 0f;
                    ny = py < 0 ? -1f : 1f;
                }

                float distInside = Math.max(0f, -sdf);
                float edgeT = clamp01(1f - distInside / bevelWidth);
                float lensFactor = edgeT * edgeT * (3f - 2f * edgeT);
                float dispPx = lensFactor * refractionStrength;
                float dispShift = lensFactor * dispersionStrength;

                float r = sampleChannel(srcPixels, optW, optH, x - nx * (dispPx + dispShift), y - ny * (dispPx + dispShift), 16);
                float g = sampleChannel(srcPixels, optW, optH, x - nx * dispPx, y - ny * dispPx, 8);
                float b = sampleChannel(srcPixels, optW, optH, x - nx * (dispPx - dispShift), y - ny * (dispPx - dispShift), 0);

                float gray = 0.2126f * r + 0.7152f * g + 0.0722f * b;
                r = clamp255(gray + (r - gray) * saturation);
                g = clamp255(gray + (g - gray) * saturation);
                b = clamp255(gray + (b - gray) * saturation);

                // Subtle neutral dark dim for legibility on bright wallpapers
                r *= (1f - contrastDim);
                g *= (1f - contrastDim);
                b *= (1f - contrastDim);

                // Pure neutral frosted white wash
                r = r * (1f - tintAlpha) + tintR * tintAlpha;
                g = g * (1f - tintAlpha) + tintG * tintAlpha;
                b = b * (1f - tintAlpha) + tintB * tintAlpha;

                // Crisp iOS Fresnel specular rim (sharp bright top-left, soft cool bottom-right bounce)
                float ndotl = -nx * lightX - ny * lightY;
                float rimBand = (float) Math.exp(-Math.pow(distInside / 1.9f, 2.0));
                float innerBand = (float) Math.exp(-Math.pow((distInside - 2.6f) / 2.2f, 2.0));
                float specPrimary = (float) Math.pow(Math.max(0f, ndotl), 2.8) * rimBand * 0.96f;
                float specBounce = (float) Math.pow(Math.max(0f, -ndotl), 3.6) * rimBand * 0.44f;
                float rimGlow = rimBand * 0.22f + innerBand * 0.07f;

                // Subtle outer thickness contour right at the extreme edge
                float outerShade = distInside < 1.1f ? (1.1f - distInside) * 0.14f : 0f;

                // Whisper of diagonal surface glass reflection
                float topSheen = clamp01(1f - (y / (optH * 0.46f))) * 0.11f;
                float addLight = (rimStrength * (specPrimary + specBounce + rimGlow)
                        + soft * .45f * clamp01(1 - distInside / spread) + topSheen - outerShade) * 255f;
                r = (r - 128) * contrast + 128;
                g = (g - 128) * contrast + 128;
                b = (b - 128) * contrast + 128;

                int ir = (int) clamp255(r + addLight);
                int ig = (int) clamp255(g + addLight);
                int ib = (int) clamp255(b + addLight);
                int ia = Math.round(alphaMask * 255f);
                dstPixels[y * optW + x] = (ia << 24) | (ir << 16) | (ig << 8) | ib;
            }
        }

        Bitmap optOut = Bitmap.createBitmap(optW, optH, Bitmap.Config.ARGB_8888);
        optOut.setPixels(dstPixels, 0, optW, 0, 0, optW, optH);
        Bitmap finalOut = Bitmap.createScaledBitmap(optOut, outW, outH, true);
        if (finalOut != optOut) {
            optOut.recycle();
        }
        return finalOut;
    }

    /**
     * Renders a crisp iOS-style analog clock glass watch face (ticks + subtle inner bezel).
     */
    public static Bitmap createAnalogDialBitmap(int size, int accentColor) {
        Bitmap output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(output);
        float c = size / 2f;
        float outerR = c - 14f;

        // Subtle recessed inner ring
        Paint faceRing = new Paint(Paint.ANTI_ALIAS_FLAG);
        faceRing.setColor(0x16FFFFFF);
        canvas.drawCircle(c, c, outerR, faceRing);

        Paint bezel = new Paint(Paint.ANTI_ALIAS_FLAG);
        bezel.setStyle(Paint.Style.STROKE);
        bezel.setStrokeWidth(2.4f);
        bezel.setShader(new LinearGradient(
                c - outerR, c - outerR, c + outerR, c + outerR,
                new int[]{0xB0FFFFFF, 0x24FFFFFF, 0x60FFFFFF},
                new float[]{0f, 0.5f, 1f},
                Shader.TileMode.CLAMP
        ));
        canvas.drawCircle(c, c, outerR, bezel);

        // 60 tick marks with prominent cardinal marks
        Paint tickPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        tickPaint.setStrokeCap(Paint.Cap.ROUND);
        for (int i = 0; i < 60; i++) {
            boolean isMajor = (i % 15 == 0);
            boolean isHour = (i % 5 == 0);
            double angle = Math.toRadians(i * 6.0 - 90.0);
            float rOuter = outerR - 10f;
            float rInner = isMajor ? rOuter - 20f : (isHour ? rOuter - 14f : rOuter - 6f);
            tickPaint.setStrokeWidth(isMajor ? 5.5f : (isHour ? 3.5f : 1.6f));
            tickPaint.setColor(isMajor ? withAlpha(accentColor, 0xF0) : (isHour ? 0xCCFFFFFF : 0x48FFFFFF));

            float x1 = (float) (c + Math.cos(angle) * rInner);
            float y1 = (float) (c + Math.sin(angle) * rInner);
            float x2 = (float) (c + Math.cos(angle) * rOuter);
            float y2 = (float) (c + Math.sin(angle) * rOuter);
            canvas.drawLine(x1, y1, x2, y2, tickPaint);
        }

        // Minimal numeral labels at 12, 3, 6, 9
        Paint numPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        numPaint.setColor(0xEEFFFFFF);
        numPaint.setTextSize(size * 0.085f);
        numPaint.setTextAlign(Paint.Align.CENTER);
        numPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        Paint.FontMetrics fm = numPaint.getFontMetrics();
        float numOffset = -(fm.ascent + fm.descent) / 2f;
        float numR = outerR - 46f;
        canvas.drawText("12", c, c - numR + numOffset, numPaint);
        canvas.drawText("3", c + numR, c + numOffset, numPaint);
        canvas.drawText("6", c, c + numR + numOffset, numPaint);
        canvas.drawText("9", c - numR, c + numOffset, numPaint);

        // Center frosted cap
        Paint cap = new Paint(Paint.ANTI_ALIAS_FLAG);
        cap.setColor(0xCCFFFFFF);
        canvas.drawCircle(c, c, 7f, cap);
        return output;
    }

    /**
     * Renders a pixel-crisp iOS-style full month calendar grid bitmap.
     */
    public static Bitmap createCalendarMonthGridBitmap(int width, int height, int accentColor) {
        return createCalendarMonthGridBitmap(width, height, accentColor, Calendar.getInstance().getFirstDayOfWeek(), false);
    }

    /**
     * Renders a pixel-crisp iOS-style full month calendar grid bitmap with configurable start day (e.g. Calendar.SATURDAY).
     */
    public static Bitmap createCalendarMonthGridBitmap(int width, int height, int accentColor, int firstDayOfWeek, boolean compact) {
        Bitmap output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(output);

        Calendar now = Calendar.getInstance();
        int todayDay = now.get(Calendar.DAY_OF_MONTH);

        Calendar cal = (Calendar) now.clone();
        cal.set(Calendar.DAY_OF_MONTH, 1);
        int daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH);
        int startOffset = (cal.get(Calendar.DAY_OF_WEEK) - firstDayOfWeek + 7) % 7;

        int cols = 7;
        int totalCells = startOffset + daysInMonth;
        int rows = (int) Math.ceil(totalCells / 7.0);
        if (rows < 5) rows = 5;

        float colW = width / (float) cols;
        float headerH = height * 0.19f;
        float gridH = height - headerH;
        float rowH = gridH / (float) rows;

        // Weekday header initials
        Paint headerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        headerPaint.setTextAlign(Paint.Align.CENTER);
        headerPaint.setTextSize(Math.min(colW * 0.36f, headerH * 0.58f));
        headerPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        Paint.FontMetrics hfm = headerPaint.getFontMetrics();
        float hBaseline = headerH * 0.5f - (hfm.ascent + hfm.descent) * 0.5f;

        Calendar headerCal = Calendar.getInstance();
        for (int c = 0; c < 7; c++) {
            int dow = ((firstDayOfWeek - 1 + c) % 7) + 1;
            headerCal.set(Calendar.DAY_OF_WEEK, dow);
            String label = headerCal.getDisplayName(Calendar.DAY_OF_WEEK, Calendar.SHORT, Locale.getDefault());
            String initial = (label != null && !label.isEmpty())
                    ? label.substring(0, 1).toUpperCase(Locale.getDefault())
                    : "";
            boolean isWeekend = (dow == Calendar.SATURDAY || dow == Calendar.SUNDAY);
            headerPaint.setColor(isWeekend ? 0x7AFFFFFF : 0xB8FFFFFF);
            canvas.drawText(initial, c * colW + colW * 0.5f, hBaseline, headerPaint);
        }

        // Day numerals
        Paint dayPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        dayPaint.setTextAlign(Paint.Align.CENTER);
        float dayTextSize = compact
                ? Math.min(colW * 0.50f, rowH * 0.62f)
                : Math.min(colW * 0.42f, rowH * 0.54f);
        dayPaint.setTextSize(dayTextSize);
        Paint.FontMetrics dfm = dayPaint.getFontMetrics();

        Paint todayPillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        todayPillPaint.setColor(withAlpha(accentColor, 0xEE));

        for (int d = 1; d <= daysInMonth; d++) {
            int cellIdx = startOffset + (d - 1);
            int row = cellIdx / 7;
            int col = cellIdx % 7;
            float cx = col * colW + colW * 0.5f;
            float cy = headerH + row * rowH + rowH * 0.5f;

            if (d == todayDay) {
                float r = Math.min(colW, rowH) * (compact ? 0.46f : 0.43f);
                canvas.drawCircle(cx, cy, r, todayPillPaint);
                dayPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
                dayPaint.setColor(isLightColor(accentColor) ? 0xFF0E1014 : 0xFFFFFFFF);
            } else {
                int dow = ((firstDayOfWeek - 1 + col) % 7) + 1;
                boolean isWeekend = (dow == Calendar.FRIDAY || dow == Calendar.SATURDAY);
                dayPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, compact ? Typeface.BOLD : Typeface.NORMAL));
                dayPaint.setColor(isWeekend ? 0x9EFFFFFF : 0xEAFFFFFF);
            }

            canvas.drawText(String.valueOf(d), cx, cy - (dfm.ascent + dfm.descent) * 0.5f, dayPaint);
        }

        return output;
    }

    private static Typeface resolveClockTypeface(int fontIndex) {
        switch (fontIndex) {
            case AppPrefs.VCLOCK_FONT_CONDENSED: {
                Typeface tf = Typeface.create("sans-serif-condensed", Typeface.BOLD);
                return tf != null ? tf : Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD);
            }
            case AppPrefs.VCLOCK_FONT_SERIF:
                return Typeface.create(Typeface.SERIF, Typeface.BOLD);
            case AppPrefs.VCLOCK_FONT_MONO:
                return Typeface.create(Typeface.MONOSPACE, Typeface.BOLD);
            case AppPrefs.VCLOCK_FONT_LIGHT: {
                Typeface tf = Typeface.create("sans-serif-light", Typeface.NORMAL);
                return tf != null ? tf : Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL);
            }
            default: {
                Typeface heavy = Typeface.create("sans-serif-black", Typeface.NORMAL);
                return heavy != null ? heavy : Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD);
            }
        }
    }

    /**
     * Produces a frameless iOS 26 style Liquid Glass digital clock where the digits themselves
     * are the refractive glass surface — zero rectangular border or box behind them.
     */
    public static Bitmap createLiquidGlassClockBitmap(
            Bitmap wallpaper,
            int outW,
            int outH,
            String[] lines,
            int blurRadius,
            int refractionPercent,
            int dispersionPercent,
            int tintPercent,
            int materialMode,
            int accentColor,
            int[] screenBounds,
            int screenW,
            int screenH,
            float offsetXPercent,
            float offsetYPercent
    ) {
        return createLiquidGlassClockBitmap(
                wallpaper, outW, outH, lines, blurRadius, refractionPercent, dispersionPercent,
                tintPercent, materialMode, accentColor, screenBounds, screenW, screenH,
                offsetXPercent, offsetYPercent, AppPrefs.VCLOCK_FONT_SANS_BLACK, AppPrefs.VCLOCK_STYLE_GLASS
        );
    }

    public static Bitmap createLiquidGlassClockBitmap(
            Bitmap wallpaper,
            int outW,
            int outH,
            String[] lines,
            int blurRadius,
            int refractionPercent,
            int dispersionPercent,
            int tintPercent,
            int materialMode,
            int accentColor,
            int[] screenBounds,
            int screenW,
            int screenH,
            float offsetXPercent,
            float offsetYPercent,
            int fontIndex,
            int visualStyle
    ) {
        return createLiquidGlassClockBitmap(
                wallpaper, outW, outH, lines, blurRadius, refractionPercent, dispersionPercent,
                tintPercent, materialMode, accentColor, screenBounds, screenW, screenH,
                offsetXPercent, offsetYPercent, fontIndex, visualStyle, 100, 16
        );
    }

    public static Bitmap createLiquidGlassClockBitmap(
            Bitmap wallpaper,
            int outW,
            int outH,
            String[] lines,
            int blurRadius,
            int refractionPercent,
            int dispersionPercent,
            int tintPercent,
            int materialMode,
            int accentColor,
            int[] screenBounds,
            int screenW,
            int screenH,
            float offsetXPercent,
            float offsetYPercent,
            int fontIndex,
            int visualStyle,
            int hSizePercent,
            int hSpacingPercent
    ) {
        // Render both vertical and horizontal glass clocks at full resolution for crisp, separated edges.
        boolean isVertical = lines.length > 1;
        int optW = isVertical ? Math.max(240, outW) : Math.max(320, outW);
        int optH = isVertical ? Math.max(240, outH) : Math.max(140, outH);

        ClockGlyphs glyphs = clockGlyphs(optW, optH, lines, fontIndex, visualStyle, hSizePercent, hSpacingPercent);
        Bitmap maskBmp = glyphs.mask;
        Paint textPaint = glyphs.paint;
        float[] lineX = glyphs.x, lineY = glyphs.y;

        // Fast path for non-refractive clean styles (Frosted Light / Accent Glow).
        if (visualStyle == AppPrefs.VCLOCK_STYLE_SOLID_LIGHT || visualStyle == AppPrefs.VCLOCK_STYLE_ACCENT_GLOW) {
            Bitmap out = Bitmap.createBitmap(optW, optH, Bitmap.Config.ARGB_8888);
            Canvas oc = new Canvas(out);
            Paint shadowP = new Paint(textPaint);
            shadowP.setColor(visualStyle == AppPrefs.VCLOCK_STYLE_ACCENT_GLOW
                    ? withAlpha(accentColor, 0x55) : 0x44000000);
            shadowP.setShadowLayer(isVertical ? 14f : 8f, 0f, 3f,
                    visualStyle == AppPrefs.VCLOCK_STYLE_ACCENT_GLOW ? accentColor : 0x88000000);
            Paint fillP = new Paint(textPaint);
            if (visualStyle == AppPrefs.VCLOCK_STYLE_ACCENT_GLOW) {
                fillP.setShader(new LinearGradient(0f, 0f, 0f, optH,
                        lightenColor(accentColor, 0.25f), accentColor, Shader.TileMode.CLAMP));
            } else {
                fillP.setShader(new LinearGradient(0f, 0f, 0f, optH,
                        0xF8FFFFFF, 0xCCF1F5F9, Shader.TileMode.CLAMP));
            }
            for (int i = 0; i < lines.length; i++) {
                if (lines[i] != null) {
                    oc.drawText(lines[i], lineX[i], lineY[i], shadowP);
                    oc.drawText(lines[i], lineX[i], lineY[i], fillP);
                }
            }
            maskBmp.recycle();
            if (outW == optW && outH == optH) {
                return out;
            }
            Bitmap scaledOut = Bitmap.createScaledBitmap(out, outW, outH, true);
            out.recycle();
            return scaledOut;
        }

        int[] maskPixels = new int[optW * optH];
        maskBmp.getPixels(maskPixels, 0, optW, 0, 0, optW, optH);
        maskBmp.recycle();

        // 2. Smooth the alpha channel with a thinner bevel for refined, crisp edges.
        float[] alpha = new float[optW * optH];
        for (int i = 0; i < alpha.length; i++) {
            alpha[i] = ((maskPixels[i] >>> 24) & 0xFF) / 255f;
        }
        int bevelBlurR = Math.max(2, Math.min(5, Math.round(Math.min(optW, optH) * 0.014f)));
        float[] smooth = blurFloatField(alpha, optW, optH, bevelBlurR);

        // 3. Prepare backdrop source pixels (either live aligned Tuned WallpaperManager or neutral optical sheen).
        int[] srcPixels = new int[optW * optH];
        boolean hasWp = wallpaper != null && !wallpaper.isRecycled();
        if (hasWp) {
            int srcW = wallpaper.getWidth();
            int srcH = wallpaper.getHeight();
            int cropX, cropY, cropW, cropH;
            if (screenW > 0 && screenH > 0) {
                float scale = Math.max((float) screenW / srcW, (float) screenH / srcH);
                int visW = Math.round(screenW / scale);
                int visH = Math.round(screenH / scale);
                int visX = Math.round((srcW - visW) * offsetXPercent / 100f);
                int visY = Math.round((srcH - visH) * offsetYPercent / 100f);
                if (screenBounds != null && screenBounds.length == 4) {
                    float sx = (float) visW / screenW;
                    float sy = (float) visH / screenH;
                    cropX = visX + Math.round(screenBounds[0] * sx);
                    cropY = visY + Math.round(screenBounds[1] * sy);
                    cropW = Math.max(10, Math.round((screenBounds[2] - screenBounds[0]) * sx));
                    cropH = Math.max(10, Math.round((screenBounds[3] - screenBounds[1]) * sy));
                } else {
                    cropW = Math.max(10, Math.min(visW, Math.round(visW * (lines.length == 1 ? 0.88f : 0.48f))));
                    cropH = Math.max(10, Math.min(visH, Math.round(cropW * ((float) optH / optW))));
                    cropX = visX + Math.round((visW - cropW) * (offsetXPercent / 100f));
                    cropY = visY + Math.round((visH - cropH) * (offsetYPercent / 100f));
                }
            } else {
                cropW = Math.max(10, Math.min(srcW, Math.round(srcW * 0.85f)));
                cropH = Math.max(10, Math.min(srcH, Math.round(cropW * ((float) optH / optW))));
                cropX = Math.round((srcW - cropW) * (offsetXPercent / 100f));
                cropY = Math.round((srcH - cropH) * (offsetYPercent / 100f));
            }
            cropX = Math.max(0, Math.min(srcW - 10, cropX));
            cropY = Math.max(0, Math.min(srcH - 10, cropY));
            cropW = Math.max(10, Math.min(srcW - cropX, cropW));
            cropH = Math.max(10, Math.min(srcH - cropY, cropH));

            Bitmap band = Bitmap.createBitmap(wallpaper, cropX, cropY, cropW, cropH);
            Bitmap scaled = Bitmap.createScaledBitmap(band, optW, optH, true);
            if (scaled == wallpaper) scaled = wallpaper.copy(Bitmap.Config.ARGB_8888, false);
            if (band != wallpaper && band != scaled) band.recycle();

            Bitmap blurred;
            if (blurRadius <= 1) {
                blurred = scaled;
            } else {
                float down = 1f + blurRadius / 6.5f;
                int sw = Math.max(16, Math.round(optW / down));
                int sh = Math.max(10, Math.round(optH / down));
                int br = Math.max(1, Math.min(8, Math.round(blurRadius / 3f)));
                Bitmap tiny = Bitmap.createScaledBitmap(scaled, sw, sh, true);
                scaled.recycle();
                Bitmap tb = fastBoxBlur(tiny, br, 2);
                tiny.recycle();
                blurred = Bitmap.createScaledBitmap(tb, optW, optH, true);
                tb.recycle();
            }
            blurred.getPixels(srcPixels, 0, optW, 0, 0, optW, optH);
            blurred.recycle();
        } else {
            // Pure neutral optical glass fallback field (shimmering white/silver gradients)
            Bitmap fallback = Bitmap.createBitmap(optW, optH, Bitmap.Config.ARGB_8888);
            Canvas fc = new Canvas(fallback);
            Paint fp = new Paint(Paint.ANTI_ALIAS_FLAG);
            fp.setShader(new LinearGradient(
                    0f, 0f, optW, optH,
                    new int[]{0xFFCBD5E1, 0xFF64748B, 0xFFE2E8F0, 0xFF475569},
                    new float[]{0f, 0.36f, 0.68f, 1f},
                    Shader.TileMode.CLAMP
            ));
            fc.drawRect(0f, 0f, optW, optH, fp);
            fallback.getPixels(srcPixels, 0, optW, 0, 0, optW, optH);
            fallback.recycle();
        }

        // Lighter, softer glyph drop shadow (no thick heavy halo bleeding between digits).
        float[] shadow = blurFloatField(alpha, optW, optH, 2);

        float refractionStrength = (refractionPercent / 100f) * 16f;
        float dispersionStrength = (dispersionPercent / 100f) * 3.4f;
        float frostAlpha = (tintPercent / 100f) * (materialMode == AppPrefs.MATERIAL_REGULAR ? 0.48f : 0.24f);
        float tintWeight = hasWp ? 0.14f : 0.26f;
        int accR = Color.red(accentColor);
        int accG = Color.green(accentColor);
        int accB = Color.blue(accentColor);

        float lx = -0.58f;
        float ly = -0.81f;

        int[] dstPixels = new int[optW * optH];
        for (int y = 0; y < optH; y++) {
            int rowOff = y * optW;
            int ym = Math.max(0, y - 1) * optW;
            int yp = Math.min(optH - 1, y + 1) * optW;
            for (int x = 0; x < optW; x++) {
                int idx = rowOff + x;
                float a = alpha[idx];

                // Soft glyph shadow outside digits for legibility on bright/busy wallpapers
                int sx = Math.max(0, x - 1);
                int sy = Math.max(0, y - 2);
                float shA = shadow[sy * optW + sx] * 0.24f;

                if (a <= 0.01f) {
                    if (shA > 0.01f) {
                        int sia = Math.min(180, Math.round(shA * 255f));
                        dstPixels[idx] = (sia << 24);
                    } else {
                        dstPixels[idx] = 0x00000000;
                    }
                    continue;
                }

                // Gradient of blurred digit mask gives clean outward normal (nx, ny) around every curve
                int xm = Math.max(0, x - 1);
                int xp = Math.min(optW - 1, x + 1);
                float gx = smooth[rowOff + xm] - smooth[rowOff + xp];
                float gy = smooth[ym + x] - smooth[yp + x];
                float gLen = (float) Math.sqrt(gx * gx + gy * gy);
                float nx = gLen > 0.001f ? gx / gLen : 0f;
                float ny = gLen > 0.001f ? gy / gLen : 0f;

                // Bevel thickness strongest near stroke edge (smooth[idx] in 0.48..0.85)
                float depth = smooth[idx];
                float edgeT = clamp01(1f - Math.max(0f, depth - 0.50f) / 0.44f);
                float lensFactor = edgeT * edgeT * (3f - 2f * edgeT);
                float disp = lensFactor * refractionStrength;
                float shift = lensFactor * dispersionStrength;

                float r = sampleChannel(srcPixels, optW, optH, x - nx * (disp + shift), y - ny * (disp + shift), 16);
                float g = sampleChannel(srcPixels, optW, optH, x - nx * disp, y - ny * disp, 8);
                float b = sampleChannel(srcPixels, optW, optH, x - nx * (disp - shift), y - ny * (disp - shift), 0);

                // Subtle saturation boost for jewel-like glass refraction
                float gray = 0.2126f * r + 0.7152f * g + 0.0722f * b;
                r = clamp255(gray + (r - gray) * 1.24f);
                g = clamp255(gray + (g - gray) * 1.24f);
                b = clamp255(gray + (b - gray) * 1.24f);

                // Pure neutral iOS glass frosting + whisper of user accent tint
                r = r * (1f - frostAlpha) + 248f * frostAlpha;
                g = g * (1f - frostAlpha) + 250f * frostAlpha;
                b = b * (1f - frostAlpha) + 255f * frostAlpha;
                r = r * (1f - tintWeight) + accR * tintWeight;
                g = g * (1f - tintWeight) + accG * tintWeight;
                b = b * (1f - tintWeight) + accB * tintWeight;

                // Razor-sharp Fresnel specular rim hugging the exact digit outlines
                float ndotl = nx * lx + ny * ly;
                float rimBand = clamp01((0.92f - depth) * 2.4f) * clamp01(gLen * 8.5f);
                float specPrimary = (float) Math.pow(Math.max(0f, ndotl), 1.8) * rimBand * 0.98f;
                float specBounce = (float) Math.pow(Math.max(0f, -ndotl), 2.8) * rimBand * 0.52f;
                float innerSheen = clamp01(1f - (y / (optH * 0.65f))) * 0.14f;
                float rimOutline = clamp01(edgeT * 0.95f) * 0.26f;

                float add = (specPrimary + specBounce + innerSheen + rimOutline) * 255f;
                int ir = (int) clamp255(r + add);
                int ig = (int) clamp255(g + add);
                int ib = (int) clamp255(b + add);

                // Composite crisp glass digit over soft drop shadow
                float outA = a + shA * (1f - a);
                if (outA < 0.004f) {
                    dstPixels[idx] = 0x00000000;
                } else {
                    int mr = (int) clamp255((ir * a) / outA);
                    int mg = (int) clamp255((ig * a) / outA);
                    int mb = (int) clamp255((ib * a) / outA);
                    int ia = (int) clamp255(outA * 255f);
                    dstPixels[idx] = (ia << 24) | (mr << 16) | (mg << 8) | mb;
                }
            }
        }

        Bitmap optOut = Bitmap.createBitmap(optW, optH, Bitmap.Config.ARGB_8888);
        optOut.setPixels(dstPixels, 0, optW, 0, 0, optW, optH);
        Bitmap finalOut = Bitmap.createScaledBitmap(optOut, outW, outH, true);
        if (finalOut != optOut) optOut.recycle();
        return finalOut;
    }

    private static float[] blurFloatField(float[] src, int w, int h, int radius) {
        float[] tmp = new float[w * h];
        float[] dst = new float[w * h];
        System.arraycopy(src, 0, dst, 0, src.length);
        for (int pass = 0; pass < 2; pass++) {
            for (int y = 0; y < h; y++) {
                float sum = 0f;
                int count = 0;
                int row = y * w;
                for (int x = -radius; x <= radius; x++) {
                    sum += dst[row + Math.max(0, Math.min(w - 1, x))];
                    count++;
                }
                for (int x = 0; x < w; x++) {
                    tmp[row + x] = sum / count;
                    sum += dst[row + Math.min(w - 1, x + radius + 1)] - dst[row + Math.max(0, x - radius)];
                }
            }
            for (int x = 0; x < w; x++) {
                float sum = 0f;
                int count = 0;
                for (int y = -radius; y <= radius; y++) {
                    sum += tmp[Math.max(0, Math.min(h - 1, y)) * w + x];
                    count++;
                }
                for (int y = 0; y < h; y++) {
                    dst[y * w + x] = sum / count;
                    sum += tmp[Math.min(h - 1, y + radius + 1) * w + x] - tmp[Math.max(0, y - radius) * w + x];
                }
            }
        }
        return dst;
    }

    /**
     * Renders a sleek 7-day horizontal glass week strip bitmap for the 4×1 calendar pill.
     */
    public static Bitmap createCalendarWeekStripBitmap(int width, int height, int accentColor) {
        Bitmap output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(output);

        Calendar now = Calendar.getInstance();
        int todayDow = now.get(Calendar.DAY_OF_WEEK);
        int todayDom = now.get(Calendar.DAY_OF_MONTH);
        int firstDow = now.getFirstDayOfWeek();

        Calendar iter = (Calendar) now.clone();
        int daysFromStart = (todayDow - firstDow + 7) % 7;
        iter.add(Calendar.DAY_OF_MONTH, -daysFromStart);

        float colW = width / 7f;
        float padV = height * 0.14f;

        Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        labelPaint.setTextAlign(Paint.Align.CENTER);
        labelPaint.setTextSize(height * 0.21f);
        labelPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));

        Paint numPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        numPaint.setTextAlign(Paint.Align.CENTER);
        numPaint.setTextSize(height * 0.34f);

        Paint activeBg = new Paint(Paint.ANTI_ALIAS_FLAG);
        activeBg.setColor(withAlpha(accentColor, 0xEC));

        Paint activeRim = new Paint(Paint.ANTI_ALIAS_FLAG);
        activeRim.setStyle(Paint.Style.STROKE);
        activeRim.setStrokeWidth(2f);
        activeRim.setColor(0xFFFFFFFF);

        Paint.FontMetrics lfm = labelPaint.getFontMetrics();
        Paint.FontMetrics nfm = numPaint.getFontMetrics();

        for (int i = 0; i < 7; i++) {
            int dom = iter.get(Calendar.DAY_OF_MONTH);
            int dow = iter.get(Calendar.DAY_OF_WEEK);
            boolean isToday = (dom == todayDom && dow == todayDow && iter.get(Calendar.MONTH) == now.get(Calendar.MONTH));
            float cx = i * colW + colW * 0.5f;

            String dowLabel = iter.getDisplayName(Calendar.DAY_OF_WEEK, Calendar.SHORT, Locale.getDefault());
            String shortDow = (dowLabel != null && dowLabel.length() >= 3)
                    ? dowLabel.substring(0, 3).toUpperCase(Locale.getDefault())
                    : (dowLabel == null ? "" : dowLabel.toUpperCase(Locale.getDefault()));

            if (isToday) {
                float pillW = Math.min(colW * 0.84f, height * 0.86f);
                RectF pill = new RectF(cx - pillW * 0.5f, padV * 0.4f, cx + pillW * 0.5f, height - padV * 0.4f);
                float pr = pill.height() * 0.36f;
                canvas.drawRoundRect(pill, pr, pr, activeBg);
                canvas.drawRoundRect(pill, pr, pr, activeRim);

                int ink = isLightColor(accentColor) ? 0xFF0E1014 : 0xFFFFFFFF;
                labelPaint.setColor(withAlpha(ink, 0xCC));
                numPaint.setColor(ink);
                numPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
            } else {
                boolean isWeekend = (dow == Calendar.SATURDAY || dow == Calendar.SUNDAY);
                labelPaint.setColor(isWeekend ? 0x70FFFFFF : 0x9EFFFFFF);
                numPaint.setColor(isWeekend ? 0xA8FFFFFF : 0xF0FFFFFF);
                numPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
            }

            float topY = height * 0.32f - (lfm.ascent + lfm.descent) * 0.5f;
            float botY = height * 0.67f - (nfm.ascent + nfm.descent) * 0.5f;
            canvas.drawText(shortDow, cx, topY, labelPaint);
            canvas.drawText(String.valueOf(dom), cx, botY, numPaint);

            iter.add(Calendar.DAY_OF_MONTH, 1);
        }

        return output;
    }

    public static Bitmap createProgressBarBitmap(float fraction, int accentColor) {
        return createProgressBarBitmap(fraction, accentColor, AppPrefs.BAR_STYLE_GLOW_PILL);
    }

    public static Bitmap createProgressBarBitmap(float fraction, int accentColor, int style) {
        int width = 520;
        int height = style == AppPrefs.BAR_STYLE_AURORA_WAVE ? 56
                : (style == AppPrefs.BAR_STYLE_SQUIGGLY ? 44 : 34);
        float cy = height / 2f;
        float clamped = Math.max(0f, Math.min(1f, fraction));

        Bitmap output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(output);

        if (style == AppPrefs.BAR_STYLE_AURORA_WAVE) {
            float trackY = 34f;
            float thumbR = 10.5f;
            float padX = thumbR + 5f;
            float fillX = padX + (width - padX * 2f) * clamped;

            // Derive a vibrant 3-stop spectrum matching the active accent (vivid blue/violet fallback for neutral white).
            float[] hsv = new float[3];
            Color.colorToHSV(accentColor, hsv);
            float baseHue = hsv[1] < 0.16f ? 215f : hsv[0];
            int colorCore = Color.HSVToColor(new float[]{baseHue, Math.max(0.78f, hsv[1]), 1f});
            int colorMid = Color.HSVToColor(new float[]{(baseHue + 42f) % 360f, 0.85f, 1f});
            int colorTail = Color.HSVToColor(new float[]{(baseHue + 325f) % 360f, 0.82f, 0.96f});

            // Inactive straight track
            Paint trackP = new Paint(Paint.ANTI_ALIAS_FLAG);
            trackP.setColor(0x4AFFFFFF);
            trackP.setStrokeWidth(4.5f);
            trackP.setStrokeCap(Paint.Cap.ROUND);
            canvas.drawLine(fillX + thumbR, trackY, width - 4f, trackY, trackP);

            // Soft organic multi-layered aurora hill rising above the filled progress segment
            if (fillX > 12f) {
                float span = Math.max(1f, fillX - 4f);
                Path outerHill = new Path();
                Path innerHill = new Path();
                outerHill.moveTo(4f, trackY);
                innerHill.moveTo(4f, trackY);
                int steps = 48;
                for (int i = 0; i <= steps; i++) {
                    float t = i / (float) steps;
                    float x = 4f + span * t;
                    float env = (float) Math.pow(Math.sin(t * Math.PI), 1.35);
                    float skew = 0.72f + 0.36f * (float) Math.sin((t * Math.PI * 1.15f) - 0.15f);
                    float hOuter = env * skew * 26f;
                    float hInner = env * (0.65f + 0.35f * (float) Math.cos(t * Math.PI * 2.0f - 0.6f)) * 16f;
                    outerHill.lineTo(x, trackY - hOuter);
                    innerHill.lineTo(x, trackY - Math.max(0f, hInner));
                }
                outerHill.lineTo(fillX, trackY);
                outerHill.close();
                innerHill.lineTo(fillX, trackY);
                innerHill.close();

                Paint auraP = new Paint(Paint.ANTI_ALIAS_FLAG);
                auraP.setShader(new LinearGradient(
                        4f, trackY, fillX, trackY,
                        new int[]{withAlpha(colorTail, 0x99), withAlpha(colorMid, 0xDD), withAlpha(colorCore, 0xE6)},
                        new float[]{0f, 0.52f, 1f},
                        Shader.TileMode.CLAMP
                ));
                canvas.drawPath(outerHill, auraP);

                Paint innerP = new Paint(Paint.ANTI_ALIAS_FLAG);
                innerP.setShader(new LinearGradient(
                        4f, trackY, fillX, trackY,
                        new int[]{withAlpha(colorMid, 0x55), withAlpha(colorCore, 0xB8), withAlpha(0xFFFFFFFF, 0x80)},
                        new float[]{0f, 0.55f, 1f},
                        Shader.TileMode.CLAMP
                ));
                canvas.drawPath(innerHill, innerP);
            }

            // Soft radial glow radiating from the playhead ring
            Paint thumbGlow = new Paint(Paint.ANTI_ALIAS_FLAG);
            thumbGlow.setShader(new RadialGradient(
                    fillX, trackY, 22f,
                    new int[]{withAlpha(colorCore, 0xCC), withAlpha(colorCore, 0x44), 0x00000000},
                    new float[]{0f, 0.50f, 1f},
                    Shader.TileMode.CLAMP
            ));
            canvas.drawCircle(fillX, trackY, 22f, thumbGlow);

            // Luminous filled line
            Paint glowLine = new Paint(Paint.ANTI_ALIAS_FLAG);
            glowLine.setColor(withAlpha(colorCore, 0x88));
            glowLine.setStrokeWidth(9.5f);
            glowLine.setStrokeCap(Paint.Cap.ROUND);
            canvas.drawLine(4f, trackY, Math.max(4f, fillX - thumbR), trackY, glowLine);

            Paint activeLine = new Paint(Paint.ANTI_ALIAS_FLAG);
            activeLine.setColor(0xFFFFFFFF);
            activeLine.setStrokeWidth(5f);
            activeLine.setStrokeCap(Paint.Cap.ROUND);
            canvas.drawLine(4f, trackY, Math.max(4f, fillX - thumbR), trackY, activeLine);

            // Hollow glowing circular ring thumb
            Paint ringFill = new Paint(Paint.ANTI_ALIAS_FLAG);
            ringFill.setColor(colorCore);
            canvas.drawCircle(fillX, trackY, thumbR - 1f, ringFill);

            Paint ringStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
            ringStroke.setStyle(Paint.Style.STROKE);
            ringStroke.setStrokeWidth(3.8f);
            ringStroke.setColor(0xFFFFFFFF);
            canvas.drawCircle(fillX, trackY, thumbR, ringStroke);
            return output;
        }

        if (style == AppPrefs.BAR_STYLE_SQUIGGLY) {
            float thumbR = 9.5f;
            float padX = thumbR + 5f;
            float fillX = padX + (width - padX * 2f) * clamped;

            // Inactive straight track
            Paint trackP = new Paint(Paint.ANTI_ALIAS_FLAG);
            trackP.setColor(0x4AFFFFFF);
            trackP.setStrokeWidth(4.5f);
            trackP.setStrokeCap(Paint.Cap.ROUND);
            canvas.drawLine(fillX, cy, width - 4f, cy, trackP);

            // Smooth animated sine-wave filled progress line
            float startX = 4f;
            float endX = Math.max(startX, fillX - thumbR * 0.45f);
            float phase = MediaState.isPlaying
                    ? (float) ((MediaState.getLivePositionMs() / 260.0) % (Math.PI * 2.0))
                    : 0f;
            float amp = 6.2f;
            float freq = (float) ((Math.PI * 2.0) / 44.0);

            Path wavePath = new Path();
            int steps = Math.max(12, Math.round((endX - startX) / 2.5f));
            for (int i = 0; i <= steps; i++) {
                float t = i / (float) steps;
                float x = startX + (endX - startX) * t;
                // Taper gently right as it meets the circular thumb
                float endTaper = clamp01((endX - x) / 14f);
                float y = cy + (float) Math.sin(x * freq - phase) * amp * endTaper;
                if (i == 0) {
                    wavePath.moveTo(x, y);
                } else {
                    wavePath.lineTo(x, y);
                }
            }

            Paint waveGlow = new Paint(Paint.ANTI_ALIAS_FLAG);
            waveGlow.setStyle(Paint.Style.STROKE);
            waveGlow.setStrokeWidth(8.5f);
            waveGlow.setStrokeCap(Paint.Cap.ROUND);
            waveGlow.setStrokeJoin(Paint.Join.ROUND);
            waveGlow.setColor(withAlpha(accentColor, 0x38));
            canvas.drawPath(wavePath, waveGlow);

            Paint waveStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
            waveStroke.setStyle(Paint.Style.STROKE);
            waveStroke.setStrokeWidth(5f);
            waveStroke.setStrokeCap(Paint.Cap.ROUND);
            waveStroke.setStrokeJoin(Paint.Join.ROUND);
            waveStroke.setColor(0xFFFFFFFF);
            canvas.drawPath(wavePath, waveStroke);

            // Solid glowing circle thumb
            Paint thumbHalo = new Paint(Paint.ANTI_ALIAS_FLAG);
            thumbHalo.setColor(withAlpha(accentColor, 0x45));
            canvas.drawCircle(fillX, cy, thumbR + 4.5f, thumbHalo);

            Paint thumbP = new Paint(Paint.ANTI_ALIAS_FLAG);
            thumbP.setColor(0xFFFFFFFF);
            canvas.drawCircle(fillX, cy, thumbR, thumbP);
            return output;
        }

        if (style == AppPrefs.BAR_STYLE_WAVEFORM) {
            int bars = 36;
            float gap = 5f;
            float barW = (width - gap * (bars - 1)) / bars;
            float[] pattern = new float[]{
                    0.32f, 0.55f, 0.85f, 0.48f, 0.92f, 0.65f, 0.42f, 0.78f,
                    1.0f, 0.60f, 0.36f, 0.74f, 0.90f, 0.52f, 0.80f, 0.44f,
                    0.96f, 0.68f, 0.38f, 0.82f, 0.62f, 0.46f, 0.88f, 0.54f,
                    0.76f, 0.94f, 0.50f, 0.72f, 0.40f, 0.84f, 0.64f, 0.48f,
                    0.78f, 0.56f, 0.38f, 0.62f
            };
            Paint activeP = new Paint(Paint.ANTI_ALIAS_FLAG);
            activeP.setShader(new LinearGradient(0f, 0f, width, 0f,
                    accentColor, lightenColor(accentColor, 0.30f), Shader.TileMode.CLAMP));
            Paint inactiveP = new Paint(Paint.ANTI_ALIAS_FLAG);
            inactiveP.setColor(0x45FFFFFF);

            int activeCount = Math.round(bars * clamped);
            for (int i = 0; i < bars; i++) {
                float bh = Math.max(6f, (height - 4f) * pattern[i % pattern.length]);
                float x = i * (barW + gap);
                float top = cy - bh / 2f;
                canvas.drawRoundRect(new RectF(x, top, x + barW, top + bh), barW / 2f, barW / 2f,
                        i < activeCount ? activeP : inactiveP);
            }
            return output;
        }

        if (style == AppPrefs.BAR_STYLE_MINIMAL) {
            float trackH = 4f;
            float thumbR = 6.5f;
            float fillX = thumbR + (width - thumbR * 2f) * clamped;
            Paint trackP = new Paint(Paint.ANTI_ALIAS_FLAG);
            trackP.setColor(0x42FFFFFF);
            canvas.drawRoundRect(new RectF(0f, cy - trackH / 2f, width, cy + trackH / 2f), trackH / 2f, trackH / 2f, trackP);
            Paint fillP = new Paint(Paint.ANTI_ALIAS_FLAG);
            fillP.setColor(0xFFFFFFFF);
            canvas.drawRoundRect(new RectF(0f, cy - trackH / 2f, fillX, cy + trackH / 2f), trackH / 2f, trackH / 2f, fillP);
            canvas.drawCircle(fillX, cy, thumbR, fillP);
            return output;
        }

        if (style == AppPrefs.BAR_STYLE_SEGMENTED) {
            int segs = 16;
            float gap = 7f;
            float segW = (width - gap * (segs - 1)) / segs;
            float segH = 9f;
            Paint activeP = new Paint(Paint.ANTI_ALIAS_FLAG);
            activeP.setShader(new LinearGradient(0f, 0f, width, 0f,
                    accentColor, lightenColor(accentColor, 0.28f), Shader.TileMode.CLAMP));
            Paint inactiveP = new Paint(Paint.ANTI_ALIAS_FLAG);
            inactiveP.setColor(0x3DFFFFFF);
            int filled = Math.round(segs * clamped);
            for (int i = 0; i < segs; i++) {
                float x = i * (segW + gap);
                canvas.drawRoundRect(new RectF(x, cy - segH / 2f, x + segW, cy + segH / 2f),
                        segH / 2f, segH / 2f, i < filled ? activeP : inactiveP);
            }
            return output;
        }

        // Default: Glow Pill (upgraded gradient track + soft capsule glow thumb).
        float trackH = 10f;
        float thumbW = 14f;
        float thumbH = 20f;
        float fillX = thumbW / 2f + (width - thumbW) * clamped;

        Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        trackPaint.setColor(0x3CFFFFFF);
        canvas.drawRoundRect(new RectF(0f, cy - trackH / 2f, width, cy + trackH / 2f), trackH / 2f, trackH / 2f, trackPaint);

        Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        fillPaint.setShader(new LinearGradient(0f, 0f, Math.max(1f, fillX), 0f,
                accentColor, lightenColor(accentColor, 0.35f), Shader.TileMode.CLAMP));
        canvas.drawRoundRect(new RectF(0f, cy - trackH / 2f, fillX, cy + trackH / 2f), trackH / 2f, trackH / 2f, fillPaint);

        Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        glowPaint.setColor(withAlpha(accentColor, 0x55));
        canvas.drawRoundRect(new RectF(fillX - thumbW / 2f - 4f, cy - thumbH / 2f - 3f,
                fillX + thumbW / 2f + 4f, cy + thumbH / 2f + 3f), 14f, 14f, glowPaint);

        Paint thumbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        thumbPaint.setColor(0xFFFFFFFF);
        canvas.drawRoundRect(new RectF(fillX - thumbW / 2f, cy - thumbH / 2f,
                fillX + thumbW / 2f, cy + thumbH / 2f), 8f, 8f, thumbPaint);
        return output;
    }

    private static float sampleChannel(int[] pixels, int w, int h, float fx, float fy, int shift) {
        int x = Math.max(0, Math.min(w - 1, Math.round(fx)));
        int y = Math.max(0, Math.min(h - 1, Math.round(fy)));
        return (pixels[y * w + x] >> shift) & 0xFF;
    }

    private static float clamp01(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }

    private static float clamp255(float v) {
        return v < 0f ? 0f : (v > 255f ? 255f : v);
    }

    private static boolean isLightColor(int color) {
        double lum = 0.2126 * Color.red(color) + 0.7152 * Color.green(color) + 0.0722 * Color.blue(color);
        return lum > 160;
    }

    private static Bitmap centerCropSquare(Bitmap source, int size) {
        int minDim = Math.min(source.getWidth(), source.getHeight());
        int xOffset = (source.getWidth() - minDim) / 2;
        int yOffset = (source.getHeight() - minDim) / 2;
        Bitmap square = Bitmap.createBitmap(source, xOffset, yOffset, minDim, minDim);
        Bitmap scaled = Bitmap.createScaledBitmap(square, size, size, true);
        if (square != source && square != scaled) {
            square.recycle();
        }
        return scaled;
    }

    private static int lightenColor(int color, float factor) {
        int r = Math.min(255, Math.round(Color.red(color) + (255 - Color.red(color)) * factor));
        int g = Math.min(255, Math.round(Color.green(color) + (255 - Color.green(color)) * factor));
        int b = Math.min(255, Math.round(Color.blue(color) + (255 - Color.blue(color)) * factor));
        return Color.rgb(r, g, b);
    }

    private static int withAlpha(int color, int alpha) {
        return (alpha << 24) | (color & 0x00FFFFFF);
    }

    private static Bitmap fastBoxBlur(Bitmap src, int radius, int passes) {
        int w = src.getWidth();
        int h = src.getHeight();
        int[] pix = new int[w * h];
        src.getPixels(pix, 0, w, 0, 0, w, h);
        int[] tmp = new int[w * h];

        for (int pass = 0; pass < passes; pass++) {
            for (int y = 0; y < h; y++) {
                int rSum = 0, gSum = 0, bSum = 0, count = 0;
                for (int x = -radius; x <= radius; x++) {
                    int cx = Math.min(w - 1, Math.max(0, x));
                    int c = pix[y * w + cx];
                    rSum += (c >> 16) & 0xFF;
                    gSum += (c >> 8) & 0xFF;
                    bSum += c & 0xFF;
                    count++;
                }
                for (int x = 0; x < w; x++) {
                    tmp[y * w + x] = 0xFF000000
                            | ((rSum / count) << 16)
                            | ((gSum / count) << 8)
                            | (bSum / count);
                    int cOut = pix[y * w + Math.max(0, x - radius)];
                    int cIn = pix[y * w + Math.min(w - 1, x + radius + 1)];
                    rSum += ((cIn >> 16) & 0xFF) - ((cOut >> 16) & 0xFF);
                    gSum += ((cIn >> 8) & 0xFF) - ((cOut >> 8) & 0xFF);
                    bSum += (cIn & 0xFF) - (cOut & 0xFF);
                }
            }
            for (int x = 0; x < w; x++) {
                int rSum = 0, gSum = 0, bSum = 0, count = 0;
                for (int y = -radius; y <= radius; y++) {
                    int cy = Math.min(h - 1, Math.max(0, y));
                    int c = tmp[cy * w + x];
                    rSum += (c >> 16) & 0xFF;
                    gSum += (c >> 8) & 0xFF;
                    bSum += c & 0xFF;
                    count++;
                }
                for (int y = 0; y < h; y++) {
                    pix[y * w + x] = 0xFF000000
                            | ((rSum / count) << 16)
                            | ((gSum / count) << 8)
                            | (bSum / count);
                    int cOut = tmp[Math.max(0, y - radius) * w + x];
                    int cIn = tmp[Math.min(h - 1, y + radius + 1) * w + x];
                    rSum += ((cIn >> 16) & 0xFF) - ((cOut >> 16) & 0xFF);
                    gSum += ((cIn >> 8) & 0xFF) - ((cOut >> 8) & 0xFF);
                    bSum += (cIn & 0xFF) - (cOut & 0xFF);
                }
            }
        }

        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        out.setPixels(pix, 0, w, 0, 0, w, h);
        return out;
    }

    static final class ClockGlyphs {
        final Bitmap mask;
        final Paint paint;
        final float[] x, y;

        ClockGlyphs(Bitmap mask, Paint paint, float[] x, float[] y) {
            this.mask = mask;
            this.paint = paint;
            this.x = x;
            this.y = y;
        }
    }

    static ClockGlyphs clockGlyphs(int optW, int optH, String[] lines, int fontIndex,
            int visualStyle, int hSizePercent, int hSpacingPercent) {
        boolean isVertical = lines.length > 1;
        // 1. Render crisp digit alpha mask using selected font & style.
        Bitmap maskBmp = Bitmap.createBitmap(optW, optH, Bitmap.Config.ARGB_8888);
        Canvas maskCanvas = new Canvas(maskBmp);
        Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(0xFFFFFFFF);
        textPaint.setTextAlign(Paint.Align.LEFT);
        textPaint.setTypeface(resolveClockTypeface(fontIndex));

        float sizeScale = Math.max(0.60f, Math.min(1.30f, hSizePercent / 100f));
        float hSpacing = Math.max(0f, Math.min(0.30f, hSpacingPercent / 100f));
        textPaint.setLetterSpacing(isVertical ? 0.05f : hSpacing);

        float maxW = optW * (isVertical ? Math.min(0.95f, 0.86f * Math.min(1.10f, sizeScale)) : Math.min(0.96f, 0.90f * Math.min(1.07f, sizeScale)));
        float maxTotalH = optH * (isVertical ? Math.min(0.94f, 0.86f * sizeScale) : Math.min(0.92f, 0.78f * sizeScale));
        float gapPct = Math.max(2f, Math.min(24f, hSpacingPercent)) / 100f;
        float lineGap = isVertical ? Math.max(optH * gapPct, 8f) : 0f;
        float textSize = isVertical ? optH * Math.min(0.56f, 0.44f * sizeScale) : optH * Math.min(1.10f, 0.80f * sizeScale);
        textPaint.setTextSize(textSize);

        // Measure actual inked bounds so digits never overlap vertically or horizontally in any font.
        Rect[] lineBounds = new Rect[lines.length];
        float maxMeasuredW = 1f;
        float totalMeasuredH = 0f;
        for (int i = 0; i < lines.length; i++) {
            Rect b = new Rect();
            String s = lines[i] == null ? "" : lines[i];
            textPaint.getTextBounds(s, 0, s.length(), b);
            lineBounds[i] = b;
            maxMeasuredW = Math.max(maxMeasuredW, b.width());
            totalMeasuredH += b.height();
            if (i < lines.length - 1) {
                totalMeasuredH += lineGap;
            }
        }
        float availHForGlyphs = Math.max(1f, maxTotalH - lineGap * (lines.length - 1));
        float rawGlyphH = Math.max(1f, totalMeasuredH - lineGap * (lines.length - 1));
        float fitScale = Math.min(maxW / maxMeasuredW, availHForGlyphs / rawGlyphH);
        if (fitScale < 1f) {
            textSize *= fitScale;
            textPaint.setTextSize(textSize);
        }

        if (visualStyle == AppPrefs.VCLOCK_STYLE_OUTLINE) {
            textPaint.setStyle(Paint.Style.STROKE);
            textPaint.setStrokeWidth(Math.max(4f, textSize * 0.042f));
            textPaint.setStrokeJoin(Paint.Join.ROUND);
        }
        float strokePad = (visualStyle == AppPrefs.VCLOCK_STYLE_OUTLINE) ? textPaint.getStrokeWidth() * 0.6f : 0f;

        // Re-measure exact pixel bounds at the final textSize.
        float blockH = strokePad;
        for (int i = 0; i < lines.length; i++) {
            Rect b = new Rect();
            String s = lines[i] == null ? "" : lines[i];
            textPaint.getTextBounds(s, 0, s.length(), b);
            lineBounds[i] = b;
            blockH += b.height();
            if (i < lines.length - 1) {
                blockH += lineGap;
            }
        }
        blockH += strokePad;

        float[] lineX = new float[lines.length];
        float[] lineY = new float[lines.length];
        float curTop = (optH - blockH) * 0.5f + strokePad;
        for (int i = 0; i < lines.length; i++) {
            Rect b = lineBounds[i];
            lineX[i] = optW * 0.5f - (b.left + b.right) * 0.5f;
            lineY[i] = curTop - b.top;
            curTop += b.height() + lineGap;
        }

        for (int i = 0; i < lines.length; i++) {
            if (lines[i] != null) {
                maskCanvas.drawText(lines[i], lineX[i], lineY[i], textPaint);
            }
        }

        return new ClockGlyphs(maskBmp, textPaint, lineX, lineY);
    }
}
