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
        int size = 320;
        Bitmap output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(output);
        float radius = size / 2f;
        float strokeWidth = 10f;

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
     * Produces a real Liquid Glass frosted background from the wallpaper provided by tuned-wallpaper.
     */
    public static Bitmap createLiquidGlassCardBitmap(Bitmap wallpaper, int outW, int outH, float cornerRadius, int accentColor, int blurStrength) {
        if (wallpaper == null || wallpaper.isRecycled()) {
            return createBlurredCardBitmap(null, outW, outH, cornerRadius, accentColor, blurStrength);
        }

        Bitmap output = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(output);
        RectF rect = new RectF(0f, 0f, outW, outH);

        // Take a wide horizontal band from the wallpaper so it matches a home-screen widget naturally.
        int srcW = wallpaper.getWidth();
        int srcH = wallpaper.getHeight();
        int cropH = Math.max(1, Math.min(srcH, Math.round(srcW * ((float) outH / (float) outW) * 1.4f)));
        int cropY = Math.max(0, (srcH - cropH) / 2);
        Bitmap band = Bitmap.createBitmap(wallpaper, 0, cropY, srcW, cropH);

        int smallW = blurStrength >= 3 ? 24 : (blurStrength == 2 ? 36 : 52);
        int smallH = Math.max(10, Math.round(smallW * ((float) outH / (float) outW)));
        int radius = blurStrength >= 3 ? 11 : (blurStrength == 2 ? 8 : 5);

        Bitmap small = Bitmap.createScaledBitmap(band, smallW, smallH, true);
        if (band != wallpaper) {
            band.recycle();
        }
        Bitmap blurred = fastBoxBlur(small, radius, 3);
        small.recycle();

        Bitmap scaledBlur = Bitmap.createScaledBitmap(blurred, outW, outH, true);
        blurred.recycle();

        ColorMatrix cm = new ColorMatrix();
        cm.setSaturation(1.3f);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColorFilter(new ColorMatrixColorFilter(cm));
        paint.setShader(new BitmapShader(scaledBlur, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, paint);
        scaledBlur.recycle();

        // Frosted liquid glass tint (translucent white sheen + subtle dark depth).
        Paint frostPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        frostPaint.setShader(new LinearGradient(
                0f, 0f, outW, outH,
                0x36FFFFFF, 0x380A0A14,
                Shader.TileMode.CLAMP
        ));
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, frostPaint);

        // Specular top-to-bottom glass reflection.
        Paint glossPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        glossPaint.setShader(new LinearGradient(
                0f, 0f, 0f, outH * 0.55f,
                0x38FFFFFF, 0x00FFFFFF,
                Shader.TileMode.CLAMP
        ));
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, glossPaint);

        // Delicate specular glass rim.
        Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        rimPaint.setStyle(Paint.Style.STROKE);
        rimPaint.setStrokeWidth(2.5f);
        rimPaint.setShader(new LinearGradient(
                0f, 0f, outW, outH,
                0x88FFFFFF, 0x22FFFFFF,
                Shader.TileMode.CLAMP
        ));
        canvas.drawRoundRect(new RectF(1.25f, 1.25f, outW - 1.25f, outH - 1.25f), cornerRadius, cornerRadius, rimPaint);

        return output;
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
