package com.tarek.tunedwidgets;

import android.content.Context;
import android.content.Intent;
import android.graphics.Rect;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Track visible widget positions so locally rendered glass can be aligned again
 * when the launcher changes page. Do not delegate rendering to Wallpaper Manager:
 * detecting a live wallpaper does not establish that it draws glass panels.
 */
final class SwipeGlass {
    private static final Map<Integer, Integer> styles = new ConcurrentHashMap<>();
    private static final Map<Integer, Integer> pages = new ConcurrentHashMap<>();
    private static boolean clearedLegacyPanels;
    private static int currentPage = -1;

    static void track(int id, int style) { styles.put(id, style); }

    static void forget(int[] ids) {
        for (int id : ids) {
            Integer style = styles.remove(id);
            if (style != null && !styles.containsValue(style)) pages.remove(style);
        }
    }

    static void disconnect(Context context) {
        pages.clear();
        currentPage = -1;
        clearLegacyPanels(context);
        clearedLegacyPanels = false;
        TunedMusicWidgetProvider.refreshAllWidgets(context);
    }

    // Clear possible leftover delegated panels from a previous experimental release,
    // but never request them or hide any local background.
    static void clearLegacyPanels(Context context) {
        Intent clear = new Intent("com.tarek.tunedwallpaper.GLASS").setPackage("com.tarek.tunedwallpaper");
        clear.putExtra("panels", new int[0]);
        context.sendBroadcast(clear, "com.tarek.tunedwallpaper.SYNC");
    }

    static boolean sync(Context context, int page, int count, Map<Integer, Rect> visible) {
        if (!clearedLegacyPanels) {
            clearLegacyPanels(context);
            clearedLegacyPanels = true;
        }
        if (count < 1 || page < 1 || page > count) return false;
        Map<Integer, Integer> previous = new HashMap<>(pages);
        // An animating page may report no children. Only clear confirmed missing pages.
        pages.entrySet().removeIf(entry -> entry.getValue() > count);
        for (int style : visible.keySet()) pages.put(style, page);
        boolean changed = currentPage != page || !previous.equals(pages);
        currentPage = page;
        return changed;
    }
}
