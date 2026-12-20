package com.tarek.tunedwidgets;

import android.app.WallpaperManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Versioned, signature-protected live panel protocol. Local bitmaps remain visible until
 * the wallpaper engine explicitly acknowledges that it has rendered the current shapes. */
final class SwipeGlass {
    static final String ACTION_READY = "com.tarek.tunedwallpaper.GLASS_READY";
    private static final String ACTION_GLASS = "com.tarek.tunedwallpaper.GLASS";
    private static final String SYNC = "com.tarek.tunedwallpaper.SYNC";
    private static final Map<Integer, Integer> styles = new ConcurrentHashMap<>();
    private static final Map<Integer, Integer> pages = new ConcurrentHashMap<>();
    private static final Map<Integer, byte[]> masks = new ConcurrentHashMap<>();
    private static final Map<Integer, String> maskKeys = new ConcurrentHashMap<>();
    private static volatile Set<Integer> accepted = new HashSet<>();
    private static final Handler main = new Handler(Looper.getMainLooper());
    private static volatile Context appContext;
    private static int currentPage = -1, pageCount = 0;
    private static int lastHash = 0;
    private static boolean resyncRequired;
    private static long sequence = SystemClock.elapsedRealtimeNanos(), lastSentAt = 0;
    private static volatile boolean enabled;
    private static Runnable timeout;

    static void track(int id, int style) { styles.put(id, style); }

    static void forget(int[] ids) {
        for (int id : ids) {
            Integer style = styles.remove(id);
            if (style != null && !styles.containsValue(style)) {
                pages.remove(style);
                masks.remove(style);
                maskKeys.remove(style);
            }
        }
        Context context = appContext;
        if (context != null) main.post(() -> publish(context, true));
    }

    static void disconnect(Context context) {
        enabled = false;
        pages.clear();
        accepted = new HashSet<>();
        if (timeout != null) main.removeCallbacks(timeout);
        Intent clear = new Intent(ACTION_GLASS).setPackage("com.tarek.tunedwallpaper");
        clear.putExtra("panels", new int[0]).putExtra("protocol", 2).putExtra("sequence", ++sequence);
        context.sendBroadcast(clear, SYNC);
        TunedMusicWidgetProvider.refreshAllWidgets(context);
    }

    static boolean draws(int style) { return enabled && accepted.contains(style); }
    static boolean hasLivePanels() { return enabled && !accepted.isEmpty(); }

    // Called on the main thread when the launcher settles, including after a missed ACK.
    static void requestResync() { resyncRequired = true; }

    private static boolean eligible(Context context) {
        android.app.WallpaperInfo info = WallpaperManager.getInstance(context).getWallpaperInfo();
        return android.os.Build.VERSION.SDK_INT >= 33 && info != null
                && "com.tarek.tunedwallpaper".equals(info.getPackageName())
                && AppPrefs.getBackdropMode(context) == AppPrefs.BACKDROP_LIQUID_GLASS;
    }

    static boolean sync(Context context, int page, int count, Map<Integer, Rect> visible) {
        appContext = context.getApplicationContext();
        boolean live = eligible(context);
        boolean changed = enabled != live || page != currentPage || count != pageCount;
        enabled = live;
        currentPage = page;
        pageCount = Math.max(1, count);
        Map<Integer, Integer> previous = new HashMap<>(pages);
        // A HyperOS page can temporarily report no children during its transition.
        // Keep previously located panels until an actual AppWidget deletion or page-count change.
        SwipePageRegistry.discover(pages, page, pageCount, visible.keySet());
        if (!live) accepted = new HashSet<>();
        boolean force = resyncRequired;
        resyncRequired = false;
        publish(context, force || changed || !previous.equals(pages));
        return changed || !previous.equals(pages);
    }

    static void updateClockMask(Context context, int style, int width, int height, String[] lines) {
        boolean vertical = style == TunedGlassWidgets.CLOCK_GLASS_VERTICAL;
        int font = vertical ? AppPrefs.getVClockFont(context) : AppPrefs.VCLOCK_FONT_SANS_BLACK;
        int visual = vertical ? AppPrefs.getVClockStyle(context) : AppPrefs.VCLOCK_STYLE_GLASS;
        int size = vertical ? AppPrefs.getVClockSize(context) : AppPrefs.getHClockSize(context);
        int spacing = vertical ? AppPrefs.getVClockGap(context) : AppPrefs.getHClockSpacing(context);
        boolean optical = visual == AppPrefs.VCLOCK_STYLE_GLASS || visual == AppPrefs.VCLOCK_STYLE_OUTLINE;
        if (!optical) {
            if (masks.remove(style) != null) {
                maskKeys.remove(style);
                Set<Integer> next = new HashSet<>(accepted); next.remove(style); accepted = next;
                main.post(() -> publish(context.getApplicationContext(), true));
            }
            return;
        }
        String key = width + "/" + height + "/" + font + "/" + visual + "/" + size + "/" + spacing + "/" + Arrays.toString(lines);
        if (key.equals(maskKeys.get(style))) return;
        Bitmap glyph = ArtworkProcessor.createGlassClockMaskBitmap(width, height, lines, font, visual, size, spacing);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        glyph.compress(Bitmap.CompressFormat.PNG, 100, out);
        glyph.recycle();
        byte[] png = out.toByteArray();
        if (png.length > 128_000) return; // Bound the cross-process transaction size.
        masks.put(style, png);
        maskKeys.put(style, key);
        main.post(() -> publish(context.getApplicationContext(), true));
    }

    private static void publish(Context context, boolean force) {
        if (currentPage < 0) return;
        enabled = eligible(context);
        if (!enabled && !accepted.isEmpty()) {
            accepted = new HashSet<>();
            main.post(() -> TunedMusicWidgetProvider.refreshAllWidgets(context));
        }
        ArrayList<Integer> encoded = new ArrayList<>();
        ArrayList<Integer> panelStyles = new ArrayList<>();
        Bundle bitmapMasks = new Bundle();
        if (enabled) for (Map.Entry<Integer, Integer> entry : pages.entrySet()) {
            int style = entry.getKey();
            if (panelStyles.size() >= 24) break;
            int[] b = AppPrefs.getStyleBounds(context, style + 100);
            if (b == null || b.length != 4 || b[2] <= b[0] || b[3] <= b[1]) continue;
            boolean clock = style == TunedGlassWidgets.CLOCK_GLASS_HORIZONTAL || style == TunedGlassWidgets.CLOCK_GLASS_VERTICAL;
            byte[] mask = masks.get(style);
            if (clock && mask == null) continue;
            encoded.add(entry.getValue());
            for (int coordinate : b) encoded.add(coordinate);
            encoded.add(clock ? -style : style == 2 || style == 5 || style == 8 || style == AppPrefs.STYLE_VINYL_BAR ? 50 : 21);
            panelStyles.add(style);
            if (clock) bitmapMasks.putByteArray("mask_" + style, mask);
        }
        int[] data = encoded.stream().mapToInt(Integer::intValue).toArray();
        int[] ids = panelStyles.stream().mapToInt(Integer::intValue).toArray();
        int blur = AppPrefs.getBlurRadius(context), bend = AppPrefs.getGlassRefraction(context),
                dispersion = AppPrefs.getGlassDispersion(context), tint = AppPrefs.getGlassTint(context);
        boolean frost = AppPrefs.getGlassMaterial(context) == AppPrefs.MATERIAL_REGULAR;
        int hash = Arrays.hashCode(data) * 31 + Arrays.hashCode(ids);
        hash = 31 * hash + currentPage; hash = 31 * hash + pageCount;
        hash = 31 * hash + blur; hash = 31 * hash + bend; hash = 31 * hash + dispersion; hash = 31 * hash + tint; hash = 31 * hash + (frost ? 1 : 0);
        for (int style : ids) hash = 31 * hash + Arrays.hashCode(masks.get(style));
        long now = SystemClock.elapsedRealtime();
        if (!force && hash == lastHash && now - lastSentAt < 1500) return;
        lastHash = hash; lastSentAt = now;
        long request = ++sequence;
        Intent intent = new Intent(ACTION_GLASS).setPackage("com.tarek.tunedwallpaper");
        intent.addFlags(Intent.FLAG_RECEIVER_FOREGROUND);
        intent.putExtra("protocol", 2).putExtra("sequence", request);
        intent.putExtra("page", currentPage).putExtra("count", pageCount).putExtra("panels", data);
        intent.putExtra("panel_styles", ids).putExtra("glyph_masks", bitmapMasks);
        android.util.DisplayMetrics dm = context.getResources().getDisplayMetrics();
        int screenWidth = dm.widthPixels, screenHeight = dm.heightPixels;
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            android.view.WindowManager wm = context.getSystemService(android.view.WindowManager.class);
            if (wm != null) {
                Rect display = wm.getMaximumWindowMetrics().getBounds();
                screenWidth = display.width(); screenHeight = display.height();
            }
        }
        intent.putExtra("screen_width", screenWidth).putExtra("screen_height", screenHeight);
        intent.putExtra("blur", blur).putExtra("bend", bend).putExtra("dispersion", dispersion);
        intent.putExtra("tint", tint).putExtra("frost", frost);
        SharedPreferences prefs = AppPrefs.prefs(context);
        for (String key : new String[]{"shade","lens","saturation","contrast","rim","angle","glow","width"}) {
            if (prefs.contains(key)) intent.putExtra(key, prefs.getInt(key, 0));
        }
        context.sendBroadcast(intent, SYNC);
        if (timeout != null) main.removeCallbacks(timeout);
        timeout = () -> {
            if (sequence == request && !accepted.isEmpty()) {
                accepted = new HashSet<>();
                TunedMusicWidgetProvider.refreshAllWidgets(context);
            }
        };
        main.postDelayed(timeout, 2200);
    }

    static void onReady(Context context, Intent intent) {
        if (intent.getIntExtra("protocol", 0) != 2 || intent.getLongExtra("sequence", -1) != sequence) return;
        if (timeout != null) main.removeCallbacks(timeout);
        Set<Integer> next = new HashSet<>();
        int[] ready = intent.getIntArrayExtra("ready_styles");
        if (eligible(context) && intent.getBooleanExtra("ready", false) && ready != null) {
            for (int style : ready) if (pages.containsKey(style)) next.add(style);
        }
        boolean changed = !accepted.equals(next);
        accepted = next;
        if (changed) TunedMusicWidgetProvider.refreshAllWidgets(context);
    }
}
