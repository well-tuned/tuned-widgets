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
        if (ACTION_WALLPAPER_OFFSET.equals(action)) {
            float xOffset = intent.getFloatExtra("x_offset", 0.5f);
            float yOffset = intent.getFloatExtra("y_offset", 0.5f);
            MediaState.liveSwipeX = Math.max(0f, Math.min(1f, xOffset));
            MediaState.liveSwipeY = Math.max(0f, Math.min(1f, yOffset));
            if (AppPrefs.getBackdropMode(context) == AppPrefs.BACKDROP_LIQUID_GLASS) {
                MediaState.forceRebuild(context);
                TunedMusicWidgetProvider.refreshAllWidgets(context);
                MainActivity.notifyStateChanged();
            }
            return;
        }

        if (ACTION_WALLPAPER_CHANGED.equals(action)) {
            PendingResult result = goAsync();
            new Thread(() -> {
                try {
                    MediaState.loadWallpaperFromProvider(context);
                    MediaState.forceRebuild(context);
                    TunedMusicWidgetProvider.refreshAllWidgets(context);
                    MainActivity.notifyStateChanged();
                } finally {
                    result.finish();
                }
            }).start();
        }
    }
}
