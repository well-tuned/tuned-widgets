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
        if (SwipeGlass.ACTION_READY.equals(action)) {
            SwipeGlass.onReady(context, intent);
            return;
        }
        boolean changed = ACTION_WALLPAPER_CHANGED.equals(action);
        if (!changed && (!ACTION_WALLPAPER_OFFSET.equals(action)
                || AppPrefs.getBackdropMode(context) != AppPrefs.BACKDROP_LIQUID_GLASS)) return;

        if (intent.getBooleanExtra("dragging", false)) {
            if (SwipeGlass.hasLivePanels()) WidgetBoundsAccessibilityService.beforeSwipe();
            else WidgetBoundsAccessibilityService.whileLocalSwipe();
            return;
        }
        WidgetBoundsAccessibilityService.wallpaperPosition(
                intent.getIntExtra("page", 1), intent.getIntExtra("count", 1));
        WidgetBoundsAccessibilityService.afterSwipe();
        if (!changed) return;
        PendingResult result = goAsync();
        int revision = sequence.incrementAndGet();
        worker.execute(() -> {
            try {
                MediaState.loadWallpaperFromProvider(context);
                MediaState.forceRebuild(context);
                if (sequence.get() == revision) {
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
