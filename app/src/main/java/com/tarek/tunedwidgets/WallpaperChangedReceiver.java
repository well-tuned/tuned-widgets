package com.tarek.tunedwidgets;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class WallpaperChangedReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !"com.tarek.tunedwallpaper.ACTION_WALLPAPER_CHANGED".equals(intent.getAction())) {
            return;
        }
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
