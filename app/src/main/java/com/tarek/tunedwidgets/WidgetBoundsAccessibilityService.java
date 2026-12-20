package com.tarek.tunedwidgets;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.graphics.Rect;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Toast;

/**
 * Automatically detects the exact screen pixel Rect of Tuned Widgets cards on the home screen.
 * Supports BOTH standard launchers (contentDescription = "Blurred Album Art") AND
 * Xiaomi HyperOS Launcher (com.miui.home:id/widget_container with contentDescription = "Tuned Widgets").
 */
public class WidgetBoundsAccessibilityService extends AccessibilityService {

    private static WidgetBoundsAccessibilityService active;

    @Override protected void onServiceConnected() {
        active = this;
        afterSwipe();
    }

    @Override public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (active == this) {
            active = null;
            SwipeGlass.disconnect(this);
        }
        super.onDestroy();
    }

    private boolean moving;
    private int offsetPage = 1, offsetPageCount = 1;

    static void wallpaperPosition(int page, int count) {
        if (active != null && page >= 1 && page <= count && count > 1) {
            active.offsetPage = page;
            active.offsetPageCount = count;
        }
    }
    private final Runnable resumeScanning = () -> {
        moving = false;
        SwipeGlass.requestResync();
        scanHome();
    };

    static void beforeSwipe() {
        if (active == null) return;
        active.moving = true;
        active.handler.removeCallbacks(active.resumeScanning);
        // The wallpaper/launcher can drop ACTION_UP or pause offset notifications.
        // Treat a short silence as a settled swipe, never freeze alignment for 8 seconds.
        active.handler.postDelayed(active.resumeScanning, 350);
    }

    static void whileLocalSwipe() {
        if (active == null) return;
        // With a legacy wallpaper / rejected live renderer, retain the old local
        // alignment path rather than suppressing accessibility until a GLASS_READY.
        active.moving = false;
        active.handler.removeCallbacks(active.resumeScanning);
        if (!active.scheduled) {
            active.scheduled = true;
            active.handler.postDelayed(active.scan, 130);
        }
    }

    static void afterSwipe() {
        if (active == null) return;
        active.handler.removeCallbacks(active.resumeScanning);
        active.moving = false;
        SwipeGlass.requestResync();
        active.handler.removeCallbacks(active.settled);
        active.handler.postDelayed(active.settled, 100);
        active.handler.removeCallbacks(active.recheck);
        active.handler.postDelayed(active.recheck, 1100);
    }

    private static volatile boolean calibrationPending = false;
    private final android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable scan = this::scanHome;
    private final java.util.Map<Integer, Rect> visible = new java.util.HashMap<>();
    private static final java.util.regex.Pattern PAGE = java.util.regex.Pattern.compile("([0-9]+)[^0-9]+([0-9]+)");
    private String lastPage = "";
    private boolean pageChanged;
    private static final java.util.regex.Pattern GLASS =
            java.util.regex.Pattern.compile("Tuned Glass ([0-9]{1,2})");

    public static void requestCalibration() {
        calibrationPending = true;
    }

    public static boolean isServiceEnabled(Context context) {
        String enabled = Settings.Secure.getString(
                context.getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        );
        if (enabled == null || enabled.isEmpty()) {
            return false;
        }
        return enabled.contains(context.getPackageName() + "/" + WidgetBoundsAccessibilityService.class.getName())
                || enabled.contains(context.getPackageName() + "/.WidgetBoundsAccessibilityService");
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null) {
            return;
        }
        CharSequence pkg = event.getPackageName();
        if (pkg != null && getPackageName().contentEquals(pkg)) {
            return;
        }

        if (pkg == null || !"com.miui.home".contentEquals(pkg) && !pkg.toString().contains("launcher")) return;
        if (!scheduled) {
            scheduled = true;
            handler.postDelayed(scan, 130);
        }
    }

    private final Runnable recheck = this::scanHome;
    private final Runnable settled = this::scanHome;
    private boolean scheduled;
    private void scanHome() {
        scheduled = false;
        if (moving) return;

        if (android.os.Build.VERSION.SDK_INT >= 33) clearCache();
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null || root.getPackageName() == null ||
                (!"com.miui.home".contentEquals(root.getPackageName())
                        && !root.getPackageName().toString().contains("launcher"))) {
            return;
        }

        DisplayMetrics dm = getResources().getDisplayMetrics();
        int screenW = dm.widthPixels;
        int screenH = dm.heightPixels;
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            android.view.WindowManager wm = getSystemService(android.view.WindowManager.class);
            if (wm != null) {
                Rect display = wm.getMaximumWindowMetrics().getBounds();
                screenW = display.width(); screenH = display.height();
            }
        }
        int[] foundCount = new int[]{0};

        try {
            visible.clear();
            scanForWidgets(root, screenW, screenH, foundCount);
        } finally {
            root.recycle();
        }

        java.util.regex.Matcher position = PAGE.matcher(lastPage);
        boolean hasPager = position.find();
        boolean changed = SwipeGlass.sync(this, hasPager ? Math.max(1, Integer.parseInt(position.group(1))) : offsetPage,
                hasPager ? Math.max(1, Integer.parseInt(position.group(2))) : offsetPageCount, visible);
        if (changed || foundCount[0] > 0 || pageChanged) {
            if (pageChanged) {
                handler.removeCallbacks(settled);
                handler.postDelayed(settled, 500);
            }
            pageChanged = false;
            boolean wasCalibrating = calibrationPending;
            calibrationPending = false;

            TunedMusicWidgetProvider.refreshAllWidgets(this);
            MainActivity.notifyStateChanged();
            if (wasCalibrating && foundCount[0] > 0) {
                Toast.makeText(this, "Auto-aligned " + foundCount[0] + " widget(s)!", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void scanForWidgets(AccessibilityNodeInfo node, int screenW, int screenH, int[] foundCount) {
        if (node == null) {
            return;
        }

        CharSequence desc = node.getContentDescription();
        if ("com.miui.home".contentEquals(node.getPackageName()) && desc != null
                && "android.widget.SeekBar".contentEquals(node.getClassName())) {
            if (!lastPage.contentEquals(desc)) {
                lastPage = desc.toString();
                pageChanged = true;
            }
        }
        String id = node.getViewIdResourceName();
        boolean root = "com.tarek.tunedwidgets:id/tuned_widget_root".equals(id);
        boolean image = "com.tarek.tunedwidgets:id/tuned_blurred_bg".equals(id);
        if ("com.tarek.tunedwidgets:id/tuned_card_container".equals(id)) {
            Rect card = new Rect();
            node.getBoundsInScreen(card);
            if (card.left > 0 && card.right < screenW && card.width() > screenW * .5f) {
                visible.put(AppPrefs.STYLE_VINYL_DISC, card);
                saveIfChanged(100 + AppPrefs.STYLE_VINYL_DISC, card, screenW, screenH, foundCount);
            }
        }
        if ((root || image) && desc != null) {
            java.util.regex.Matcher marker = GLASS.matcher(desc);
            Rect bounds = new Rect();
            node.getBoundsInScreen(bounds);
            if (marker.find() && bounds.left >= 0 && bounds.right <= screenW && bounds.top >= 0
                    && bounds.bottom <= screenH && bounds.height() > Math.round(24 * getResources().getDisplayMetrics().density)) {
                int style = Integer.parseInt(marker.group(1));
                if (root) {
                    int pad = Math.round(4 * getResources().getDisplayMetrics().density);
                    bounds.inset(pad, pad);
                }
                visible.put(style, bounds);
                saveIfChanged(style + 100, bounds, screenW, screenH, foundCount);
            }
        }

        // HyperOS sometimes exposes only the outer host of a 4x2 music widget.
        if (desc != null && "Tuned Widgets".contentEquals(desc) && node.getChildCount() == 0 && id == null) {
            Rect host = new Rect();
            node.getBoundsInScreen(host);
            float density = getResources().getDisplayMetrics().density;
            if (host.width() > screenW * .85f && host.height() > 150 * density
                    && host.left >= 0 && host.right <= screenW) {
                int center = host.centerY() - Math.round(8.5f * density);
                int half = Math.round(44 * density);
                Rect card = new Rect(host.left + Math.round(65 * density), center - half,
                        host.right - Math.round(19 * density), center + half);
                visible.put(AppPrefs.STYLE_VINYL_DISC, card);
                saveIfChanged(100 + AppPrefs.STYLE_VINYL_DISC, card, screenW, screenH, foundCount);
            }
        }
        int childCount = node.getChildCount();
        for (int i = 0; i < childCount; i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            if (child != null) {
                scanForWidgets(child, screenW, screenH, foundCount);
                child.recycle();
            }
        }
    }

    private void saveIfChanged(int style, Rect r, int screenW, int screenH, int[] foundCount) {
        int[] prev = AppPrefs.getStyleBounds(this, style);
        if (prev == null
                || Math.abs(prev[0] - r.left) > 4
                || Math.abs(prev[1] - r.top) > 4
                || Math.abs(prev[2] - r.right) > 4
                || Math.abs(prev[3] - r.bottom) > 4) {
            AppPrefs.saveStyleBounds(this, style, r.left, r.top, r.right, r.bottom);
            foundCount[0]++;
        }
    }

    @Override
    public void onInterrupt() {
    }
}
