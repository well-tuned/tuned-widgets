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
 * Automatically detects the exact screen pixel Rect of Tuned Widgets cards on the home screen
 * using AccessibilityService (no root, no screen recording needed).
 * Once calibrated, each widget crops and refracts the exact wallpaper patch behind it.
 */
public class WidgetBoundsAccessibilityService extends AccessibilityService {

    private static volatile boolean calibrationPending = false;
    private long lastCheckMs = 0L;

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
        // Avoid inspecting our own app UI.
        CharSequence pkg = event.getPackageName();
        if (pkg != null && getPackageName().contentEquals(pkg)) {
            return;
        }

        long now = System.currentTimeMillis();
        if (!calibrationPending && now - lastCheckMs < 1500L) {
            return;
        }
        lastCheckMs = now;

        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) {
            return;
        }

        DisplayMetrics dm = getResources().getDisplayMetrics();
        int screenW = dm.widthPixels;
        int screenH = dm.heightPixels;
        int[] bestCount = new int[]{0};

        try {
            scanForWidgets(root, screenW, screenH, bestCount);
        } finally {
            root.recycle();
        }

        if (bestCount[0] > 0) {
            boolean wasCalibrating = calibrationPending;
            calibrationPending = false;
            MediaState.forceRebuild(this);
            TunedMusicWidgetProvider.refreshAllWidgets(this);
            MainActivity.notifyStateChanged();
            if (wasCalibrating) {
                Toast.makeText(this, "Auto-aligned " + bestCount[0] + " widget(s)!", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void scanForWidgets(AccessibilityNodeInfo node, int screenW, int screenH, int[] foundCount) {
        if (node == null) {
            return;
        }

        CharSequence desc = node.getContentDescription();
        if (desc != null && "Blurred Album Art".contentEquals(desc)) {
            Rect r = new Rect();
            node.getBoundsInScreen(r);
            // Sanity check: must be a real widget-sized rectangle on screen.
            if (r.width() >= screenW * 0.35f && r.height() >= 80 && r.left >= 0 && r.top >= 0
                    && r.right <= screenW + 10 && r.bottom <= screenH + 10) {
                int style = classifyStyleByHeight(r, screenW);
                int[] prev = AppPrefs.getStyleBounds(this, style);
                if (prev == null
                        || Math.abs(prev[0] - r.left) > 4
                        || Math.abs(prev[1] - r.top) > 4
                        || Math.abs(prev[2] - r.right) > 4
                        || Math.abs(prev[3] - r.bottom) > 4) {
                    AppPrefs.saveStyleBounds(this, style, r.left, r.top, r.right, r.bottom);
                    // Also save percentage fallback for the picker/preview.
                    int maxY = Math.max(1, screenH - r.height());
                    int maxX = Math.max(1, screenW - r.width());
                    AppPrefs.setWallpaperOffsetX(this, Math.round((r.left / (float) maxX) * 100f));
                    AppPrefs.setWallpaperOffsetY(this, Math.round((r.top / (float) maxY) * 100f));
                    foundCount[0]++;
                }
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

    private int classifyStyleByHeight(Rect r, int screenW) {
        float aspect = (float) r.height() / (float) Math.max(1, r.width());
        if (aspect < 0.25f) {
            return AppPrefs.STYLE_MINIMAL_PILL;
        }
        // Distinguish Vinyl Disc vs Wide Glass Bar using left edge padding/size heuristic.
        if (r.width() < screenW * 0.80f) {
            return AppPrefs.STYLE_VINYL_DISC;
        }
        return AppPrefs.STYLE_WIDE_GLASS;
    }

    @Override
    public void onInterrupt() {
    }
}
