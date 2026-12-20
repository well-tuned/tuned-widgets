package com.tarek.tunedwidgets;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

/** Replace any cached transparent RemoteViews immediately after an in-place update. */
public final class WidgetUpgradeReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        if (intent == null || !Intent.ACTION_MY_PACKAGE_REPLACED.equals(intent.getAction())) return;
        final PendingResult pending = goAsync();
        final Context app = context.getApplicationContext();
        new Thread(() -> {
            try {
                SwipeGlass.clearLegacyPanels(app);
                MediaState.forceRebuild(app);
                TunedMusicWidgetProvider.refreshAllWidgets(app);
            } catch (Exception e) {
                Log.w("TunedWidgets", "Unable to refresh widgets immediately after upgrade", e);
            } finally {
                pending.finish();
            }
        }, "widget-upgrade-refresh").start();
    }
}
