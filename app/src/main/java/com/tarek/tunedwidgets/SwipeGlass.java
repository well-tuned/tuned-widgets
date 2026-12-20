package com.tarek.tunedwidgets;

import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Shader;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.widget.RemoteViews;
import java.util.concurrent.ConcurrentHashMap;

final class SwipeGlass {
    private static final ConcurrentHashMap<Integer, SwipeGlass> cards = new ConcurrentHashMap<>();
    private static final Handler handler = new Handler(Looper.getMainLooper());
    private static Runnable restore;
    private static Bitmap source;
    private static Bitmap texture;
    private static int radius;
    private final int style;
    private final int layout;

    private SwipeGlass(int style, int layout) {
        this.style = style;
        this.layout = layout;
    }

    static void track(int id, int style, int layout) {
        cards.put(id, new SwipeGlass(style, layout));
    }

    static void forget(int[] ids) {
        for (int id : ids) cards.remove(id);
    }

    static void cancelRestore() {
        if (restore != null) handler.removeCallbacks(restore);
        restore = null;
    }

    static void scheduleRestore(Context context) {
        cancelRestore();
        Context app = context.getApplicationContext();
        restore = () -> TunedMusicWidgetProvider.refreshAllWidgets(app);
        handler.postDelayed(restore, 650);
    }

    // The same screen repeats on adjacent launcher pages. Wrapping the sample
    // handles incoming and outgoing cards without knowing their page numbers.
    static void draw(Context context, float travel) {
        Bitmap photo = MediaState.wallpaperBitmap;
        if (photo == null || cards.isEmpty()) return;
        DisplayMetrics dm = context.getResources().getDisplayMetrics();
        int blur = AppPrefs.getBlurRadius(context);
        int h = Math.round(240f * dm.heightPixels / dm.widthPixels);
        if (source != photo || radius != blur || texture.getHeight() != h) {
            Bitmap preview = Bitmap.createBitmap(240, h, Bitmap.Config.ARGB_8888);
            float scale = Math.max(240f / photo.getWidth(), (float) h / photo.getHeight());
            Matrix crop = new Matrix();
            crop.setScale(scale, scale);
            crop.postTranslate((240 - photo.getWidth() * scale) / 2f, (h - photo.getHeight() * scale) / 2f);
            new Canvas(preview).drawBitmap(photo, crop, new Paint(Paint.FILTER_BITMAP_FLAG));
            texture = blur == 0 ? preview : ArtworkProcessor.fastBoxBlur(preview, Math.min(16, blur), 2);
            source = photo;
            radius = blur;
        }
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        cards.forEach((id, card) -> {
            int[] bounds = AppPrefs.getStyleBounds(context, card.style + 100);
            if (bounds == null) return;
            float scale = 240f / dm.widthPixels;
            int width = Math.max(1, Math.round((bounds[2] - bounds[0]) * scale));
            int height = Math.max(1, Math.round((bounds[3] - bounds[1]) * scale));
            Bitmap frame = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(frame);
            BitmapShader shader = new BitmapShader(texture, Shader.TileMode.REPEAT, Shader.TileMode.CLAMP);
            Matrix offset = new Matrix();
            offset.setTranslate(-bounds[0] * scale - travel * 240, -bounds[1] * scale);
            shader.setLocalMatrix(offset);
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            paint.setShader(shader);
            paint.setAlpha(255 - AppPrefs.prefs(context).getInt("transmission", 65) * 255 / 100);
            float corner = height * (width > height * 3 ? .5f : .21f);
            canvas.drawRoundRect(0, 0, width, height, corner, corner, paint);
            canvas.drawBitmap(ArtworkProcessor.createPureIosGlassCardBitmap(width, height, corner,
                    AppPrefs.getGlassTint(context), AppPrefs.getGlassMaterial(context)), 0, 0, null);
            RemoteViews patch = new RemoteViews(context.getPackageName(), card.layout);
            patch.setImageViewBitmap(R.id.tuned_blurred_bg, frame);
            manager.partiallyUpdateAppWidget(id, patch);
        });
    }
}
