package com.tarek.tunedwidgets;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;

public final class ArtworkProcessor {

    public static final int DEFAULT_ACCENT_COLOR = 0xFFFF649B;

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
                if (hsv[2] < 0.28f || hsv[1] < 0.20f) {
                    continue;
                }
                float score = hsv[1] * 0.72f + hsv[2] * 0.28f;
                if (score > bestScore) {
                    bestScore = score;
                    hsv[2] = Math.max(0.84f, hsv[2]);
                    hsv[1] = Math.min(0.95f, Math.max(0.48f, hsv[1]));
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
        float strokeWidth = 10f;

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
            Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            bgPaint.setShader(new LinearGradient(
                    0f, 0f, size, size,
                    darkenColor(borderColor, 0.35f), 0xFF10101A,
                    Shader.TileMode.CLAMP
            ));
            canvas.drawCircle(radius, radius, radius - strokeWidth / 2f, bgPaint);

            Paint groovePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            groovePaint.setStyle(Paint.Style.STROKE);
            groovePaint.setStrokeWidth(2.5f);
            groovePaint.setColor(0x28FFFFFF);
            canvas.drawCircle(radius, radius, radius * 0.78f, groovePaint);
            canvas.drawCircle(radius, radius, radius * 0.62f, groovePaint);
            canvas.drawCircle(radius, radius, radius * 0.46f, groovePaint);
        }

        canvas.restore();

        // Subtle classic vinyl record center hole & spindle ring.
        if (showVinylHole) {
            Paint outerRing = new Paint(Paint.ANTI_ALIAS_FLAG);
            outerRing.setColor(0x66000000);
            canvas.drawCircle(radius, radius, 26f, outerRing);

            Paint accentRing = new Paint(Paint.ANTI_ALIAS_FLAG);
            accentRing.setStyle(Paint.Style.STROKE);
            accentRing.setStrokeWidth(3.5f);
            accentRing.setColor(borderColor);
            canvas.drawCircle(radius, radius, 22f, accentRing);

            Paint holePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            holePaint.setColor(0xFF0D0D14);
            canvas.drawCircle(radius, radius, 12f, holePaint);
        }

        // Vibrant outer accent ring.
        Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(strokeWidth);
        borderPaint.setColor(borderColor);
        canvas.drawCircle(radius, radius, radius - strokeWidth / 2f, borderPaint);

        return output;
    }

    public static Bitmap createRoundedSquareArtBitmap(Bitmap source, int size, float cornerRadius, int accentColor) {
        Bitmap output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(output);
        RectF rect = new RectF(0f, 0f, size, size);

        if (source != null && !source.isRecycled()) {
            Bitmap scaled = centerCropSquare(source, size);
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setShader(new BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
            canvas.drawRoundRect(rect, cornerRadius, cornerRadius, paint);
            if (scaled != source) {
                scaled.recycle();
            }
        } else {
            Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
            bg.setShader(new LinearGradient(
                    0f, 0f, size, size,
                    accentColor, 0xFF191928,
                    Shader.TileMode.CLAMP
            ));
            canvas.drawRoundRect(rect, cornerRadius, cornerRadius, bg);
        }
        return output;
    }

    /**
     * Produces a rich, deeply blurred album-art card background with boosted color saturation
     * and subtle translucent depth — zero harsh border stroke.
     */
    public static Bitmap createBlurredCardBitmap(Bitmap source, int outW, int outH, float cornerRadius, int accentColor, int blurStrength) {
        Bitmap output = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(output);
        RectF rect = new RectF(0f, 0f, outW, outH);

        if (source != null && !source.isRecycled()) {
            int smallW = blurStrength >= 3 ? 28 : (blurStrength == 2 ? 40 : 56);
            int smallH = Math.max(12, Math.round(smallW * ((float) outH / (float) outW)));
            int radius = blurStrength >= 3 ? 10 : (blurStrength == 2 ? 7 : 4);

            Bitmap small = Bitmap.createScaledBitmap(source, smallW, smallH, true);
            Bitmap blurred = fastBoxBlur(small, radius, 3);
            small.recycle();

            Bitmap scaledBlur = Bitmap.createScaledBitmap(blurred, outW, outH, true);
            blurred.recycle();

            // Boost saturation slightly so blurred colors pop richly even on moody covers.
            ColorMatrix cm = new ColorMatrix();
            cm.setSaturation(1.45f);
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setColorFilter(new ColorMatrixColorFilter(cm));
            paint.setShader(new BitmapShader(scaledBlur, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
            canvas.drawRoundRect(rect, cornerRadius, cornerRadius, paint);
            scaledBlur.recycle();

            // Soft dark tint + subtle accent glow so text stays crisp without killing the blur colors.
            int tintLeft = withAlpha(darkenColor(accentColor, 0.25f), 0x8A);
            int tintRight = 0x660B0B12;
            Paint scrimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            scrimPaint.setShader(new LinearGradient(
                    0f, 0f, outW, outH,
                    tintLeft, tintRight,
                    Shader.TileMode.CLAMP
            ));
            canvas.drawRoundRect(rect, cornerRadius, cornerRadius, scrimPaint);
        } else {
            int left = withAlpha(darkenColor(accentColor, 0.42f), 0xEE);
            int right = withAlpha(darkenColor(accentColor, 0.16f), 0xEE);
            Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            bgPaint.setShader(new LinearGradient(
                    0f, 0f, outW, outH,
                    left, right,
                    Shader.TileMode.CLAMP
            ));
            canvas.drawRoundRect(rect, cornerRadius, cornerRadius, bgPaint);
        }

        // Ultra-subtle top highlight glow (liquid glass feel without a boxy stroke).
        Paint highlightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        highlightPaint.setShader(new LinearGradient(
                0f, 0f, 0f, outH * 0.45f,
                0x24FFFFFF, 0x00FFFFFF,
                Shader.TileMode.CLAMP
        ));
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, highlightPaint);

        return output;
    }

    /**
     * Produces a real iOS 26 / QWEA0 Liquid-Glass-Android style rounded-rect glass card:
     * - Adjustable multi-pass backdrop blur + saturation boost
     * - Real rounded-rect SDF refraction (edge compression ring)
     * - Physical per-channel chromatic dispersion (RGB spectral fringes along the rim)
     * - Fresnel directional specular rim light (top-left primary + bottom-right bounce)
     * - Regular vs Clear material luminance-adaptive tint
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
            int materialMode
    ) {
        return createLiquidGlassCardBitmap(
                wallpaper, outW, outH, cornerRadius, accentColor,
                blurRadius, refractionPercent, dispersionPercent, tintPercent, materialMode,
                50, 50, null, 0, 0
        );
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
            int offsetXPercent,
            int offsetYPercent,
            int[] screenBounds,
            int screenW,
            int screenH
    ) {
        if (wallpaper == null || wallpaper.isRecycled()) {
            return createBlurredCardBitmap(null, outW, outH, cornerRadius, accentColor, blurRadius > 14 ? 3 : (blurRadius > 6 ? 2 : 1));
        }

        // Crop the EXACT rectangle underneath the widget using true CENTER_CROP wallpaper mapping.
        int srcW = wallpaper.getWidth();
        int srcH = wallpaper.getHeight();
        int cropX, cropY, cropW, cropH;

        if (screenW > 0 && screenH > 0) {
            // Compute the visible wallpaper rectangle matching TunedLiveWallpaperService's exact xOffset/yOffset!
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
                // Exact pixel coordinates from AccessibilityService mapped through CENTER_CROP!
                float scaleX = (float) visW / (float) screenW;
                float scaleY = (float) visH / (float) screenH;
                cropX = visX + Math.round(screenBounds[0] * scaleX);
                cropY = visY + Math.round(screenBounds[1] * scaleY);
                cropW = Math.max(10, Math.round((screenBounds[2] - screenBounds[0]) * scaleX));
                cropH = Math.max(10, Math.round((screenBounds[3] - screenBounds[1]) * scaleY));
            } else {
                cropW = Math.max(10, Math.round(visW * 0.90f));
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

        // Render optical pass at crisp half-res (320x110) then upscale smoothly for speed & zero lag.
        int optW = Math.max(160, outW / 2);
        int optH = Math.max(60, outH / 2);
        float optCorner = cornerRadius / 2f;

        Bitmap baseScaled = Bitmap.createScaledBitmap(band, optW, optH, true);
        if (band != wallpaper) {
            band.recycle();
        }

        Bitmap blurredSrc;
        if (blurRadius <= 0) {
            blurredSrc = baseScaled;
        } else {
            // Scale down proportionally to blur radius for smooth, wide Gaussian-like blur.
            float downFactor = 1f + (blurRadius / 6f);
            int smallW = Math.max(16, Math.round(optW / downFactor));
            int smallH = Math.max(8, Math.round(optH / downFactor));
            int boxR = Math.max(1, Math.min(10, Math.round(blurRadius / 2.6f)));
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

        // Measure average backdrop luminance for adaptive tint.
        double lumSum = 0;
        int step = Math.max(1, srcPixels.length / 400);
        int samples = 0;
        for (int i = 0; i < srcPixels.length; i += step) {
            int p = srcPixels[i];
            lumSum += 0.2126 * ((p >> 16) & 0xFF) + 0.7152 * ((p >> 8) & 0xFF) + 0.0722 * (p & 0xFF);
            samples++;
        }
        float avgLum = (float) (lumSum / Math.max(1, samples)) / 255f;

        float refractionStrength = (refractionPercent / 100f) * 18f;
        float dispersionStrength = (dispersionPercent / 100f) * 4.5f;
        float tintAlpha = (tintPercent / 100f) * (materialMode == AppPrefs.MATERIAL_REGULAR ? 0.55f : 0.28f);
        float saturation = materialMode == AppPrefs.MATERIAL_REGULAR ? 1.25f : 1.45f;

        // Tint base color adapts to wallpaper brightness (dark on bright, subtle frosted white/dark on dark).
        int tintR, tintG, tintB;
        if (materialMode == AppPrefs.MATERIAL_REGULAR) {
            if (avgLum > 0.55f) {
                tintR = 240; tintG = 244; tintB = 250;
            } else {
                tintR = 20; tintG = 22; tintB = 34;
            }
        } else {
            // Clear material keeps media super transparent with slight dimming for text readability.
            tintR = 16; tintG = 18; tintB = 28;
        }

        int[] dstPixels = new int[optW * optH];
        float halfW = optW * 0.5f;
        float halfH = optH * 0.5f;
        float bevelWidth = Math.max(8f, Math.min(optW, optH) * 0.26f);

        // Directional light vector (top-left).
        float lx = -0.60f;
        float ly = -0.80f;

        for (int y = 0; y < optH; y++) {
            float py = y - halfH + 0.5f;
            for (int x = 0; x < optW; x++) {
                float px = x - halfW + 0.5f;

                // Rounded-rect Signed Distance Field (SDF).
                float qx = Math.abs(px) - (halfW - optCorner);
                float qy = Math.abs(py) - (halfH - optCorner);
                float mx = Math.max(qx, 0f);
                float my = Math.max(qy, 0f);
                float outside = (float) Math.sqrt(mx * mx + my * my);
                float inside = Math.min(Math.max(qx, qy), 0f);
                float sdf = outside + inside - optCorner;

                // Smooth anti-aliased edge mask.
                if (sdf > 1.0f) {
                    dstPixels[y * optW + x] = 0x00000000;
                    continue;
                }
                float alphaMask = sdf <= -1.0f ? 1f : clamp01(0.5f - sdf * 0.5f);

                // Compute surface normal from SDF gradient.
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

                // Edge refraction factor (strongest in the bevel ring right inside the rim).
                float distInside = Math.max(0f, -sdf);
                float edgeT = clamp01(1f - distInside / bevelWidth);
                // Smooth curved glass lens profile.
                float lensFactor = edgeT * edgeT * (3f - 2f * edgeT);
                float dispPx = lensFactor * refractionStrength;
                float dispShift = lensFactor * dispersionStrength;

                // Per-channel chromatic dispersion along the surface normal.
                float r = sampleChannel(srcPixels, optW, optH, x - nx * (dispPx + dispShift), y - ny * (dispPx + dispShift), 16);
                float g = sampleChannel(srcPixels, optW, optH, x - nx * dispPx, y - ny * dispPx, 8);
                float b = sampleChannel(srcPixels, optW, optH, x - nx * (dispPx - dispShift), y - ny * (dispPx - dispShift), 0);

                // Saturation boost so refracted colors glow vibrantly.
                float gray = 0.2126f * r + 0.7152f * g + 0.0722f * b;
                r = clamp255(gray + (r - gray) * saturation);
                g = clamp255(gray + (g - gray) * saturation);
                b = clamp255(gray + (b - gray) * saturation);

                // Adaptive glass tint wash.
                r = r * (1f - tintAlpha) + tintR * tintAlpha;
                g = g * (1f - tintAlpha) + tintG * tintAlpha;
                b = b * (1f - tintAlpha) + tintB * tintAlpha;

                // Normal-driven Fresnel specular rim highlight (primary top-left + bounce bottom-right).
                float ndotl = nx * lx + ny * ly;
                float rimBand = (float) Math.exp(-Math.pow(distInside / 2.2f, 2.0));
                float specPrimary = (float) Math.pow(Math.max(0f, ndotl), 3.0) * rimBand * 0.85f;
                float specBounce = (float) Math.pow(Math.max(0f, -ndotl), 4.0) * rimBand * 0.35f;
                float rimGlow = rimBand * 0.16f;
                float specTotal = specPrimary + specBounce + rimGlow;

                // Subtle top-surface glass sheen.
                float topSheen = clamp01(1f - (y / (optH * 0.55f))) * 0.09f;
                float addLight = (specTotal + topSheen) * 255f;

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

    public static Bitmap createProgressBarBitmap(float fraction, int accentColor) {
        int width = 520;
        int height = 28;
        float cy = height / 2f;
        float trackH = 10f;
        float thumbR = 11f;
        float clamped = Math.max(0f, Math.min(1f, fraction));
        float fillX = thumbR + (width - thumbR * 2f) * clamped;

        Bitmap output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(output);

        Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        trackPaint.setColor(0x45FFFFFF);
        canvas.drawRoundRect(new RectF(0f, cy - trackH / 2f, width, cy + trackH / 2f), trackH / 2f, trackH / 2f, trackPaint);

        Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        fillPaint.setColor(accentColor);
        canvas.drawRoundRect(new RectF(0f, cy - trackH / 2f, fillX, cy + trackH / 2f), trackH / 2f, trackH / 2f, fillPaint);

        // Soft halo behind thumb dot.
        Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        glowPaint.setColor(withAlpha(accentColor, 0x55));
        canvas.drawCircle(fillX, cy, thumbR + 4f, glowPaint);

        canvas.drawCircle(fillX, cy, thumbR, fillPaint);
        return output;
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

    private static int darkenColor(int color, float factor) {
        int r = Math.round(Color.red(color) * factor);
        int g = Math.round(Color.green(color) * factor);
        int b = Math.round(Color.blue(color) * factor);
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
}
