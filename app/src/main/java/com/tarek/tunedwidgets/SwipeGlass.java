package com.tarek.tunedwidgets;

import android.app.WallpaperManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Rect;
import java.util.HashMap;
import java.util.Map;

final class SwipeGlass {
    private static final Map<Integer, Integer> styles = new java.util.concurrent.ConcurrentHashMap<>();
    private static final Map<Integer, Integer> pages = new java.util.concurrent.ConcurrentHashMap<>();
    private static volatile boolean enabled;
    private static int revision;
    private static int currentPage, pageCount;

    static void tick(Context context) {
        if (currentPage > 0) sync(context, currentPage, pageCount, java.util.Collections.emptyMap());
    }

    static void track(int id, int style) {
        styles.put(id, style);
    }

    static void forget(int[] ids) {
        for (int id : ids) {
            Integer style = styles.remove(id);
            if (style != null) pages.remove(style);
        }
    }

    static void disconnect(Context context) {
        revision++;
        currentPage = 0;
        enabled = false;
        pages.clear();
        Intent clear = new Intent("com.tarek.tunedwallpaper.GLASS");
        clear.setPackage("com.tarek.tunedwallpaper");
        clear.putExtra("panels", new int[0]);
        context.sendBroadcast(clear, "com.tarek.tunedwallpaper.SYNC");
        TunedMusicWidgetProvider.refreshAllWidgets(context);
    }

    static boolean draws(int style) {
        return enabled && pages.containsKey(style);
    }

    static boolean sync(Context context, int page, int count, Map<Integer, Rect> visible) {
        android.app.WallpaperInfo info = WallpaperManager.getInstance(context).getWallpaperInfo();
        boolean live = android.os.Build.VERSION.SDK_INT >= 33 && info != null && "com.tarek.tunedwallpaper".equals(info.getPackageName())
                && AppPrefs.getBackdropMode(context) == AppPrefs.BACKDROP_LIQUID_GLASS;
        currentPage = page;
        pageCount = count;
        int version = ++revision;
        boolean changed = enabled && !live;
        if (!live) enabled = false;
        Map<Integer, Integer> previous = new HashMap<>(pages);
        // HyperOS can expose an empty page while its widgets are still animating.
        // Reassign on discovery and remove deleted instances in forget().
        pages.entrySet().removeIf(entry -> entry.getValue() > count);
        for (int style : visible.keySet()) pages.put(style, page);
        Intent intent = new Intent("com.tarek.tunedwallpaper.GLASS");
        int[] data = new int[live ? pages.size() * 6 : 0];
        int i = 0;
        if (live) for (Map.Entry<Integer, Integer> entry : pages.entrySet()) {
            int style = entry.getKey();
            int[] b = AppPrefs.getStyleBounds(context, style + 100);
            if (b == null) continue;
            data[i++] = entry.getValue();
            for (int coordinate : b) data[i++] = coordinate;
            data[i++] = GlassShape.encode(context, intent, style, b);
        }
        intent.addFlags(Intent.FLAG_RECEIVER_FOREGROUND);
        intent.setPackage("com.tarek.tunedwallpaper");
        intent.putExtra("page", page).putExtra("count", count).putExtra("panels", java.util.Arrays.copyOf(data, i));
        intent.putExtra("blur", AppPrefs.getBlurRadius(context));
        intent.putExtra("bend", AppPrefs.getGlassRefraction(context));
        intent.putExtra("dispersion", AppPrefs.getGlassDispersion(context));
        intent.putExtra("tint", AppPrefs.getGlassTint(context));
        intent.putExtra("frost", AppPrefs.getGlassMaterial(context) == AppPrefs.MATERIAL_REGULAR);
        intent.putExtra("vClockOpacity", AppPrefs.getVClockOpacity(context));
        intent.putExtra("hClockOpacity", AppPrefs.getHClockOpacity(context));
        SharedPreferences prefs = AppPrefs.prefs(context);
        for (String key : new String[]{"shade","lens","saturation","contrast","rim","angle","glow","width"}) {
            if (prefs.contains(key)) intent.putExtra(key, prefs.getInt(key, 0));
        }
        Context app = context.getApplicationContext();
        app.sendOrderedBroadcast(intent, "com.tarek.tunedwallpaper.SYNC",
                new android.content.BroadcastReceiver() {
                    @Override public void onReceive(Context ignored, Intent result) {
                        if (version != revision) return;
                        boolean rendered = live && getResultCode() == android.app.Activity.RESULT_OK;
                        if (enabled != rendered) {
                            enabled = rendered;
                            TunedMusicWidgetProvider.refreshAllWidgets(app);
                        }
                    }
                }, null, android.app.Activity.RESULT_CANCELED, null, null);
        return changed || !previous.equals(pages);
    }
}
