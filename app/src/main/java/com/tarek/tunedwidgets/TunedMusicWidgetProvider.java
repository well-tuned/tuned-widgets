package com.tarek.tunedwidgets;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.util.DisplayMetrics;
import android.widget.RemoteViews;

/**
 * Shared base renderer for all Tuned Music home screen widgets.
 * Each widget style subclasses this as its own independent AppWidgetProvider,
 * so users can place multiple different widgets on the home screen at once.
 */
public abstract class TunedMusicWidgetProvider extends AppWidgetProvider {

    public static final String ACTION_PLAY_PAUSE = "com.tarek.tunedwidgets.ACTION_PLAY_PAUSE";
    public static final String ACTION_NEXT = "com.tarek.tunedwidgets.ACTION_NEXT";
    public static final String ACTION_PREV = "com.tarek.tunedwidgets.ACTION_PREV";
    public static final String ACTION_OPEN_APP = "com.tarek.tunedwidgets.ACTION_OPEN_APP";

    private static final Class<?>[] ALL_PROVIDERS = new Class<?>[]{
            VinylDiscWidgetProvider.class,
            VinylBarWidgetProvider.class,
            WideGlassWidgetProvider.class,
            MinimalPillWidgetProvider.class
    };

    protected abstract int getStyle();

    @Override
    public void onDeleted(Context context, int[] ids) {
        SwipeGlass.forget(ids);
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        MediaNotificationListener.requestRefresh(context);
        for (int appWidgetId : appWidgetIds) {
            updateWidgetForStyle(context, appWidgetManager, appWidgetId, getStyle(), getClass());
        }
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager, int id, android.os.Bundle options) {
        updateWidgetForStyle(context, manager, id, getStyle(), getClass());
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        if (intent == null || intent.getAction() == null) {
            return;
        }
        switch (intent.getAction()) {
            case ACTION_PLAY_PAUSE:
                MediaNotificationListener.togglePlayPause(context);
                // Let the actual MediaSession playback callback confirm pause/resume.
                break;
            case ACTION_NEXT:
                MediaNotificationListener.skipToNext(context);
                break;
            case ACTION_PREV:
                MediaNotificationListener.skipToPrevious(context);
                break;
            case ACTION_OPEN_APP:
                MediaNotificationListener.openTargetApp(context);
                break;
            default:
                break;
        }
    }

    private static String lastElapsed = "";

    /**
     * Partial animation frames only: no wallpaper rendering, metadata or full widget rebinding.
     * Both visible progress bars use the same monotonic playback position.
     */
    public static boolean refreshPlaybackFrame(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        if (manager == null) return false;
        int[] vinylIds = manager.getAppWidgetIds(new ComponentName(context, VinylDiscWidgetProvider.class));
        int[] compactIds = manager.getAppWidgetIds(new ComponentName(context, VinylBarWidgetProvider.class));
        int[] wideIds = manager.getAppWidgetIds(new ComponentName(context, WideGlassWidgetProvider.class));
        if (vinylIds.length == 0 && compactIds.length == 0 && wideIds.length == 0) return false;

        Bitmap vinyl = vinylIds.length == 0 && compactIds.length == 0 ? null : MediaState.createSpinningVinylBitmap(context);
        Bitmap bar = ArtworkProcessor.createProgressBarBitmap(MediaState.getProgressFraction(),
                MediaState.accentColor, AppPrefs.getMusicBarStyle(context));
        String elapsed = MediaState.formatTime(MediaState.getLivePositionMs());
        boolean changedSecond = !elapsed.equals(lastElapsed);
        lastElapsed = elapsed;
        updateFrame(context, manager, vinylIds, R.layout.widget_tuned_music, vinyl, bar, elapsed, changedSecond);
        updateFrame(context, manager, compactIds, R.layout.widget_vinyl_bar, vinyl, bar, elapsed, changedSecond);
        updateFrame(context, manager, wideIds, R.layout.widget_wide_glass, null, bar, elapsed, changedSecond);
        return true;
    }

    private static void updateFrame(Context context, AppWidgetManager manager, int[] ids,
                                    int layout, Bitmap vinyl, Bitmap bar, String elapsed,
                                    boolean changedSecond) {
        if (ids.length == 0) return;
        RemoteViews partial = new RemoteViews(context.getPackageName(), layout);
        if (vinyl != null) partial.setImageViewBitmap(R.id.tuned_disc_art, vinyl);
        partial.setImageViewBitmap(R.id.tuned_progress_img, bar);
        if (changedSecond) partial.setTextViewText(R.id.tuned_elapsed, elapsed);
        manager.partiallyUpdateAppWidget(ids, partial);
    }

    public static void refreshAllWidgets(Context context) {
        refreshMusicWidgets(context);
        TunedGlassWidgets.refreshAllTimeAndCalendarWidgets(context);
    }

    static void refreshMusicWidgets(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        if (manager == null) {
            return;
        }
        for (Class<?> providerClass : ALL_PROVIDERS) {
            int style = styleForProvider(providerClass);
            int[] ids = manager.getAppWidgetIds(new ComponentName(context, providerClass));
            for (int id : ids) {
                updateWidgetForStyle(context, manager, id, style, providerClass);
            }
        }
    }

    private static int styleForProvider(Class<?> cls) {
        if (cls == VinylBarWidgetProvider.class) return AppPrefs.STYLE_VINYL_BAR;
        if (cls == WideGlassWidgetProvider.class) {
            return AppPrefs.STYLE_WIDE_GLASS;
        }
        if (cls == MinimalPillWidgetProvider.class) {
            return AppPrefs.STYLE_MINIMAL_PILL;
        }
        return AppPrefs.STYLE_VINYL_DISC;
    }

    private static void updateWidgetForStyle(
            Context context,
            AppWidgetManager manager,
            int appWidgetId,
            int style,
            Class<?> providerClass
    ) {
        MediaState.ensureBitmaps(context);
        int accent = MediaState.accentColor;

        int layoutRes;
        if (style == AppPrefs.STYLE_VINYL_BAR) {
            layoutRes = R.layout.widget_vinyl_bar;
        } else if (style == AppPrefs.STYLE_WIDE_GLASS) {
            layoutRes = R.layout.widget_wide_glass;
        } else if (style == AppPrefs.STYLE_MINIMAL_PILL) {
            layoutRes = R.layout.widget_minimal_pill;
        } else {
            layoutRes = R.layout.widget_tuned_music;
        }

        RemoteViews views = new RemoteViews(context.getPackageName(), layoutRes);

        views.setOnClickPendingIntent(R.id.tuned_info_container, createBroadcastPendingIntent(context, providerClass, ACTION_OPEN_APP, appWidgetId, 10 + style * 10));
        views.setOnClickPendingIntent(R.id.tuned_btn_next, createBroadcastPendingIntent(context, providerClass, ACTION_NEXT, appWidgetId, 13 + style * 10));

        views.setTextViewText(R.id.tuned_title, MediaState.title);
        views.setTextColor(R.id.tuned_title, (style == AppPrefs.STYLE_VINYL_DISC || style == AppPrefs.STYLE_VINYL_BAR) ? accent : 0xFFFFFFFF);
        views.setTextViewText(R.id.tuned_artist, MediaState.artist);

        Bitmap widgetGlassBg = buildPerWidgetGlassBackground(context, appWidgetId, style, accent);

        if (style == AppPrefs.STYLE_MINIMAL_PILL) {
            views.setOnClickPendingIntent(R.id.tuned_btn_play_pause, createBroadcastPendingIntent(context, providerClass, ACTION_PLAY_PAUSE, appWidgetId, 12 + style * 10));
            views.setImageViewResource(
                    R.id.tuned_btn_play_pause,
                    MediaState.isPlaying ? R.drawable.ic_pause : R.drawable.ic_play
            );
            views.setImageViewBitmap(R.id.tuned_blurred_bg, widgetGlassBg);
            views.setImageViewBitmap(R.id.tuned_disc_art, MediaState.discBitmap);
        } else {
            views.setOnClickPendingIntent(R.id.tuned_btn_prev, createBroadcastPendingIntent(context, providerClass, ACTION_PREV, appWidgetId, 11 + style * 10));
            views.setImageViewBitmap(R.id.tuned_blurred_bg, widgetGlassBg);

            long livePos = MediaState.getLivePositionMs();
            views.setTextViewText(R.id.tuned_elapsed, MediaState.formatTime(livePos));
            views.setTextColor(R.id.tuned_elapsed, accent);
            views.setTextViewText(R.id.tuned_duration, MediaState.formatTime(MediaState.durationMs));
            views.setTextColor(R.id.tuned_duration, accent);
            views.setImageViewBitmap(
                    R.id.tuned_progress_img,
                    ArtworkProcessor.createProgressBarBitmap(
                            MediaState.getProgressFraction(), accent, AppPrefs.getMusicBarStyle(context))
            );

            if (style == AppPrefs.STYLE_WIDE_GLASS) {
                views.setOnClickPendingIntent(R.id.tuned_btn_play_pause, createBroadcastPendingIntent(context, providerClass, ACTION_PLAY_PAUSE, appWidgetId, 12 + style * 10));
                views.setImageViewResource(
                        R.id.tuned_btn_play_pause,
                        MediaState.isPlaying ? R.drawable.ic_pause : R.drawable.ic_play
                );
                views.setImageViewBitmap(R.id.tuned_square_art, MediaState.squareArtBitmap);
            } else {
                // Vinyl Disc widget: no overlaid Play button; tapping the spinning disc toggles Play/Pause!
                views.setOnClickPendingIntent(R.id.tuned_disc_art, createBroadcastPendingIntent(context, providerClass, ACTION_PLAY_PAUSE, appWidgetId, 12 + style * 10));
                views.setImageViewBitmap(R.id.tuned_disc_art, MediaState.createSpinningVinylBitmap(context));
            }
        }

        views.setContentDescription(R.id.tuned_blurred_bg, "Tuned Glass " + style);
        manager.updateAppWidget(appWidgetId, views);
        SwipeGlass.track(appWidgetId, style);
    }

    private static Bitmap buildPerWidgetGlassBackground(Context context, int appWidgetId, int style, int accent) {
        int outH = style == AppPrefs.STYLE_VINYL_BAR ? 120 : style == AppPrefs.STYLE_MINIMAL_PILL ? 150 : 220;
        float corner = style == AppPrefs.STYLE_VINYL_BAR ? 60f : style == AppPrefs.STYLE_MINIMAL_PILL ? 75f : 48f;
        return MediaState.buildWidgetGlassBackground(context, style, 640, outH, corner);
    }

    private static PendingIntent createBroadcastPendingIntent(
            Context context,
            Class<?> providerClass,
            String action,
            int appWidgetId,
            int requestCode
    ) {
        Intent intent = new Intent(context, providerClass);
        intent.setAction(action);
        intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId);
        return PendingIntent.getBroadcast(
                context,
                appWidgetId * 100 + requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }
}
