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

    public static final int STYLE_VINYL_COMPACT = 15;

    private static final Class<?>[] ALL_PROVIDERS = new Class<?>[]{
            VinylDiscWidgetProvider.class,
            VinylCompactWidgetProvider.class,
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
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        if (intent == null || intent.getAction() == null) {
            return;
        }
        switch (intent.getAction()) {
            case ACTION_PLAY_PAUSE:
                MediaNotificationListener.togglePlayPause(context);
                MediaState.isPlaying = !MediaState.isPlaying;
                refreshAllWidgets(context);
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

    public static boolean hasActiveVinylWidgets(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        if (manager == null) {
            return false;
        }
        int[] big = manager.getAppWidgetIds(new ComponentName(context, VinylDiscWidgetProvider.class));
        int[] compact = manager.getAppWidgetIds(new ComponentName(context, VinylCompactWidgetProvider.class));
        return (big != null && big.length > 0) || (compact != null && compact.length > 0);
    }

    /**
     * Ultra-lightweight partial update that spins the cached 192x192 vinyl disc at high FPS
     * and optionally refreshes the progress bar / elapsed time without touching the glass backdrop.
     */
    public static void refreshVinylSpinOnly(Context context) {
        refreshVinylSpinOnly(context, true, true);
    }

    public static void refreshVinylSpinOnly(Context context, boolean updateBar, boolean updateTime) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        if (manager == null) {
            return;
        }
        int[] bigIds = manager.getAppWidgetIds(new ComponentName(context, VinylDiscWidgetProvider.class));
        int[] compactIds = manager.getAppWidgetIds(new ComponentName(context, VinylCompactWidgetProvider.class));
        boolean hasBig = bigIds != null && bigIds.length > 0;
        boolean hasCompact = compactIds != null && compactIds.length > 0;
        if (!hasBig && !hasCompact) {
            return;
        }
        Bitmap vinyl = MediaState.createSpinningVinylBitmap(context);
        Bitmap bar = updateBar
                ? ArtworkProcessor.createProgressBarBitmap(
                        MediaState.getProgressFraction(), MediaState.accentColor, AppPrefs.getMusicBarStyle(context))
                : null;
        String elapsed = updateTime ? MediaState.formatTime(MediaState.getLivePositionMs()) : null;

        if (hasBig) {
            for (int id : bigIds) {
                RemoteViews partial = new RemoteViews(context.getPackageName(), R.layout.widget_tuned_music);
                partial.setImageViewBitmap(R.id.tuned_disc_art, vinyl);
                if (bar != null) partial.setImageViewBitmap(R.id.tuned_progress_img, bar);
                if (elapsed != null) partial.setTextViewText(R.id.tuned_elapsed, elapsed);
                manager.partiallyUpdateAppWidget(id, partial);
            }
        }
        if (hasCompact) {
            for (int id : compactIds) {
                RemoteViews partial = new RemoteViews(context.getPackageName(), R.layout.widget_vinyl_compact);
                partial.setImageViewBitmap(R.id.tuned_disc_art, vinyl);
                if (bar != null) partial.setImageViewBitmap(R.id.tuned_progress_img, bar);
                if (elapsed != null) partial.setTextViewText(R.id.tuned_elapsed, elapsed);
                manager.partiallyUpdateAppWidget(id, partial);
            }
        }
    }

    public static void refreshAllWidgets(Context context) {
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
        TunedGlassWidgets.refreshAllTimeAndCalendarWidgets(context);
    }

    private static int styleForProvider(Class<?> cls) {
        if (cls == VinylCompactWidgetProvider.class) {
            return STYLE_VINYL_COMPACT;
        }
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
        if (style == STYLE_VINYL_COMPACT) {
            layoutRes = R.layout.widget_vinyl_compact;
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
        views.setTextColor(R.id.tuned_title, (style == AppPrefs.STYLE_VINYL_DISC || style == STYLE_VINYL_COMPACT) ? accent : 0xFFFFFFFF);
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
        boolean isPill = (style == AppPrefs.STYLE_MINIMAL_PILL || style == STYLE_VINYL_COMPACT);
        int outH = isPill ? 148 : 220;
        float corner = isPill ? 74f : 48f;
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
