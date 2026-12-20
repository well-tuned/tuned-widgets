package com.tarek.tunedwidgets;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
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

    public static Bitmap createCircularDiscBitmap(Bitmap source, int borderColor, float rotationDegrees, boolean showVinylHole) {
        int size = 320;
        Bitmap output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(output);
        float radius = size / 2f;
        float strokeWidth = 7f;

        canvas.save();
        if (rotationDegrees != 0f) {
            canvas.rotate(rotationDegrees, radius, radius);
        }

        if (source != null && !source.isRecycled()) {
            Bitmap scaled = centerCropSquare(source, size);
            Paint imagePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            imagePaint.setShader(new BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
            canvas.drawCircle(radius, radius, radius - strokeWidth / 2f, imagePaint);
            if (scaled != source) {
                scaled.recycle();
            }
        } else {
            // Neutral smoked-glass vinyl record (no purple tint)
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
            groovePaint.setStrokeWidth(2f);
            groovePaint.setColor(0x26FFFFFF);
            canvas.drawCircle(radius, radius, radius * 0.80f, groovePaint);
            canvas.drawCircle(radius, radius, radius * 0.67f, groovePaint);
            canvas.drawCircle(radius, radius, radius * 0.54f, groovePaint);
            canvas.drawCircle(radius, radius, radius * 0.41f, groovePaint);

            // Subtle diagonal specular reflection on the vinyl surface
            Paint sheen = new Paint(Paint.ANTI_ALIAS_FLAG);
            sheen.setShader(new LinearGradient(
                    0f, 0f, size, size,
                    new int[]{0x28FFFFFF, 0x00FFFFFF, 0x16FFFFFF},
                    new float[]{0f, 0.48f, 1f},
                    Shader.TileMode.CLAMP
            ));
            canvas.drawCircle(radius, radius, radius - strokeWidth / 2f, sheen);
        }

        canvas.restore();

        if (showVinylHole) {
            Paint outerRing = new Paint(Paint.ANTI_ALIAS_FLAG);
            outerRing.setColor(0x55000000);
            canvas.drawCircle(radius, radius, 26f, outerRing);

            Paint glassRing = new Paint(Paint.ANTI_ALIAS_FLAG);
            glassRing.setStyle(Paint.Style.STROKE);
            glassRing.setStrokeWidth(2.5f);
            glassRing.setColor(withAlpha(borderColor, 0xCC));
            canvas.drawCircle(radius, radius, 21f, glassRing);

            Paint holePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            holePaint.setColor(0xFF0D0E12);
            canvas.drawCircle(radius, radius, 11f, holePaint);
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
            int materialMode
    ) {
        return createLiquidGlassCardBitmap(
                wallpaper, outW, outH, cornerRadius, accentColor,
                blurRadius, refractionPercent, dispersionPercent, tintPercent, materialMode,
                50, 50, null, 0, 0
        );
    }

    /**
     * Real iOS 26 style Liquid Glass optical pass:
     * - Exact CENTER_CROP wallpaper alignment with Tuned WallpaperManager
     * - Multi-pass backdrop blur with neutral luminance-adaptive frosting (zero purple cast)
     * - Rounded-rect SDF curved lens refraction
     * - Subtle RGB chromatic dispersion along the beveled rim
     * - Crisp directional Fresnel specular rim + outer lens thickness contour
     */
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
            int offsetXPercent,
            int offsetYPercent,
            int[] screenBounds,
            int screenW,
            int screenH
    ) {
        if (wallpaper == null || wallpaper.isRecycled()) {
            return createPureIosGlassCardBitmap(outW, outH, cornerRadius, tintPercent, materialMode);
        }

        int srcW = wallpaper.getWidth();
        int srcH = wallpaper.getHeight();
        int cropX, cropY, cropW, cropH;

        if (screenW > 0 && screenH > 0) {
            float screenAspect = (float) screenW / (float) screenH;
            float wpAspect = (float) srcW / (float) srcH;
            int visX = 0, visY = 0, visW = srcW, visH = srcH;
            if (wpAspect > screenAspect) {
                visW = Math.max(10, Math.round(srcH * screenAspect));
                int maxVisX = Math.max(0, srcW - visW);
                visX = Math.round(maxVisX * (Math.max(0, Math.min(100, offsetXPercent)) / 100f));
            } else {
                visH = Math.max(10, Math.round(srcW / screenAspect));
                int maxVisY = Math.max(0, srcH - visH);
                visY = Math.round(maxVisY * (Math.max(0, Math.min(100, offsetYPercent)) / 100f));
            }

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
        if (band != wallpaper) {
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
        float saturation = materialMode == AppPrefs.MATERIAL_REGULAR ? 1.18f : 1.28f;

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
        float bevelWidth = Math.max(10f, Math.min(optW, optH) * 0.28f);

        float lx = -0.58f;
        float ly = -0.81f;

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
                float ndotl = nx * lx + ny * ly;
                float rimBand = (float) Math.exp(-Math.pow(distInside / 1.9f, 2.0));
                float innerBand = (float) Math.exp(-Math.pow((distInside - 2.6f) / 2.2f, 2.0));
                float specPrimary = (float) Math.pow(Math.max(0f, ndotl), 2.8) * rimBand * 0.96f;
                float specBounce = (float) Math.pow(Math.max(0f, -ndotl), 3.6) * rimBand * 0.44f;
                float rimGlow = rimBand * 0.22f + innerBand * 0.07f;

                // Subtle outer thickness contour right at the extreme edge
                float outerShade = distInside < 1.1f ? (1.1f - distInside) * 0.14f : 0f;

                // Whisper of diagonal surface glass reflection
                float topSheen = clamp01(1f - (y / (optH * 0.46f))) * 0.11f;
                float addLight = (specPrimary + specBounce + rimGlow + topSheen - outerShade) * 255f;

                int ir = (int) clamp255(r + addLight);
                int ig = (int) clamp255(g + addLight);
                int ib = (int) clamp255(b + addLight);
                int ia = (int) (alphaMask * 255f);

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
        Bitmap output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(output);

        Calendar now = Calendar.getInstance();
        int todayDay = now.get(Calendar.DAY_OF_MONTH);
        int firstDayOfWeek = now.getFirstDayOfWeek(); // locale aware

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
        float dayTextSize = Math.min(colW * 0.42f, rowH * 0.54f);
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
                float r = Math.min(colW, rowH) * 0.43f;
                canvas.drawCircle(cx, cy, r, todayPillPaint);
                dayPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
                dayPaint.setColor(isLightColor(accentColor) ? 0xFF0E1014 : 0xFFFFFFFF);
            } else {
                int dow = ((firstDayOfWeek - 1 + col) % 7) + 1;
                boolean isWeekend = (dow == Calendar.SATURDAY || dow == Calendar.SUNDAY);
                dayPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
                dayPaint.setColor(isWeekend ? 0x92FFFFFF : 0xEAFFFFFF);
            }

            canvas.drawText(String.valueOf(d), cx, cy - (dfm.ascent + dfm.descent) * 0.5f, dayPaint);
        }

        return output;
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
        int width = 520;
        int height = 28;
        float cy = height / 2f;
        float trackH = 8f;
        float thumbR = 9f;
        float clamped = Math.max(0f, Math.min(1f, fraction));
        float fillX = thumbR + (width - thumbR * 2f) * clamped;

        Bitmap output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(output);

        Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        trackPaint.setColor(0x38FFFFFF);
        canvas.drawRoundRect(new RectF(0f, cy - trackH / 2f, width, cy + trackH / 2f), trackH / 2f, trackH / 2f, trackPaint);

        Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        fillPaint.setColor(accentColor);
        canvas.drawRoundRect(new RectF(0f, cy - trackH / 2f, fillX, cy + trackH / 2f), trackH / 2f, trackH / 2f, fillPaint);

        Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        glowPaint.setColor(withAlpha(accentColor, 0x44));
        canvas.drawCircle(fillX, cy, thumbR + 4f, glowPaint);

        canvas.drawCircle(fillX, cy, thumbR, fillPaint);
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
}
