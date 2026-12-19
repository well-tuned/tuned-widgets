package com.tarek.tunedwidgets;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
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
        Bitmap sample = Bitmap.createScaledBitmap(bitmap, 16, 16, true);
        float bestScore = -1f;
        int bestColor = DEFAULT_ACCENT_COLOR;
        float[] hsv = new float[3];

        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int pixel = sample.getPixel(x, y);
                Color.colorToHSV(pixel, hsv);
                if (hsv[2] < 0.30f || hsv[1] < 0.22f) {
                    continue;
                }
                float score = hsv[1] * 0.7f + hsv[2] * 0.3f;
                if (score > bestScore) {
                    bestScore = score;
                    hsv[2] = Math.max(0.80f, hsv[2]);
                    hsv[1] = Math.min(0.95f, Math.max(0.45f, hsv[1]));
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
            int minDim = Math.min(source.getWidth(), source.getHeight());
            int xOffset = (source.getWidth() - minDim) / 2;
            int yOffset = (source.getHeight() - minDim) / 2;
            Bitmap square = Bitmap.createBitmap(source, xOffset, yOffset, minDim, minDim);
            Bitmap scaled = Bitmap.createScaledBitmap(square, size, size, true);
            if (square != source && square != scaled) {
                square.recycle();
            }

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
                    0xFF2B1328, 0xFF14182E,
                    Shader.TileMode.CLAMP
            ));
            canvas.drawCircle(radius, radius, radius - strokeWidth / 2f, bgPaint);

            // Subtle vinyl grooves.
            Paint groovePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            groovePaint.setStyle(Paint.Style.STROKE);
            groovePaint.setStrokeWidth(2f);
            groovePaint.setColor(0x22FFFFFF);
            canvas.drawCircle(radius, radius, radius * 0.78f, groovePaint);
            canvas.drawCircle(radius, radius, radius * 0.62f, groovePaint);
            canvas.drawCircle(radius, radius, radius * 0.46f, groovePaint);
        }

        // Colored accent ring around the circular disc.
        Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(strokeWidth);
        borderPaint.setColor(borderColor);
        canvas.drawCircle(radius, radius, radius - strokeWidth / 2f, borderPaint);

        return output;
    }

    public static Bitmap createBlurredCardBitmap(Bitmap source) {
        int outW = 640;
        int outH = 220;
        float cornerRadius = 40f;

        Bitmap output = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(output);
        RectF rect = new RectF(0f, 0f, outW, outH);

        if (source != null && !source.isRecycled()) {
            Bitmap small = Bitmap.createScaledBitmap(source, 48, 22, true);
            Bitmap blurred = fastBoxBlur(small, 6);
            small.recycle();

            Bitmap scaledBlur = Bitmap.createScaledBitmap(blurred, outW, outH, true);
            blurred.recycle();

            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setShader(new BitmapShader(scaledBlur, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
            canvas.drawRoundRect(rect, cornerRadius, cornerRadius, paint);
            scaledBlur.recycle();

            // Dark gradient scrim for crisp contrast on text and timestamps.
            Paint scrimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            scrimPaint.setShader(new LinearGradient(
                    0f, 0f, outW, outH,
                    0xB80A0A12, 0x8012101A,
                    Shader.TileMode.CLAMP
            ));
            canvas.drawRoundRect(rect, cornerRadius, cornerRadius, scrimPaint);
        } else {
            Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            bgPaint.setShader(new LinearGradient(
                    0f, 0f, outW, outH,
                    0xE6221122, 0xE6141422,
                    Shader.TileMode.CLAMP
            ));
            canvas.drawRoundRect(rect, cornerRadius, cornerRadius, bgPaint);
        }

        // Subtle glass edge border.
        Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(2f);
        strokePaint.setColor(0x28FFFFFF);
        canvas.drawRoundRect(new RectF(1f, 1f, outW - 1f, outH - 1f), cornerRadius, cornerRadius, strokePaint);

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
        trackPaint.setColor(0x4DFFFFFF);
        canvas.drawRoundRect(new RectF(0f, cy - trackH / 2f, width, cy + trackH / 2f), trackH / 2f, trackH / 2f, trackPaint);

        Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        fillPaint.setColor(accentColor);
        canvas.drawRoundRect(new RectF(0f, cy - trackH / 2f, fillX, cy + trackH / 2f), trackH / 2f, trackH / 2f, fillPaint);

        canvas.drawCircle(fillX, cy, thumbR, fillPaint);
        return output;
    }

    private static Bitmap fastBoxBlur(Bitmap src, int radius) {
        int w = src.getWidth();
        int h = src.getHeight();
        int[] pix = new int[w * h];
        src.getPixels(pix, 0, w, 0, 0, w, h);
        int[] tmp = new int[w * h];

        for (int pass = 0; pass < 2; pass++) {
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
