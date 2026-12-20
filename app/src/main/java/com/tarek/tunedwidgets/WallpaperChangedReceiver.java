package com.tarek.tunedwidgets;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class WallpaperChangedReceiver extends BroadcastReceiver {

    public static final String ACTION_WALLPAPER_CHANGED = "com.tarek.tunedwallpaper.ACTION_WALLPAPER_CHANGED";
    public static final String ACTION_WALLPAPER_OFFSET = "com.tarek.tunedwallpaper.ACTION_WALLPAPER_OFFSET";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || intent.getAction() == null) {
            return;
        }
        String action = intent.getAction();
        boolean changed = ACTION_WALLPAPER_CHANGED.equals(action);
        if (!changed && (!ACTION_WALLPAPER_OFFSET.equals(action)
                || AppPrefs.getBackdropMode(context) != AppPrefs.BACKDROP_LIQUID_GLASS)) return;

        float travel = intent.getFloatExtra("travel", Float.NaN);
        if (Float.isFinite(travel)) {
            SwipeGlass.scheduleRestore(context);
        } else {
            SwipeGlass.cancelRestore();
            WidgetBoundsAccessibilityService.afterSwipe();
        }
        PendingResult result = goAsync();
        int revision = sequence.incrementAndGet();
        worker.execute(() -> {
            try {
                if (changed) {
                    MediaState.loadWallpaperFromProvider(context);
                    MediaState.forceRebuild(context);
                }
                if (sequence.get() == revision) {
                    if (Float.isFinite(travel)) {
                        SwipeGlass.draw(context, travel);
                        return;
                    }
                    TunedMusicWidgetProvider.refreshAllWidgets(context);
                    MainActivity.notifyStateChanged();
                }
            } finally {
                result.finish();
            }
        });
    }

    private static final java.util.concurrent.ExecutorService worker =
            java.util.concurrent.Executors.newSingleThreadExecutor();
    private static final java.util.concurrent.atomic.AtomicInteger sequence =
            new java.util.concurrent.atomic.AtomicInteger();
}
