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
        CharSequence pkg = event.getPackageName();
        if (pkg != null && getPackageName().contentEquals(pkg)) {
            return;
        }

        long now = System.currentTimeMillis();
        if (!calibrationPending && now - lastCheckMs < 1200L) {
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
        int[] foundCount = new int[]{0};

        try {
            scanForWidgets(root, screenW, screenH, foundCount);
        } finally {
            root.recycle();
        }

        if (foundCount[0] > 0) {
            boolean wasCalibrating = calibrationPending;
            calibrationPending = false;
            MediaState.forceRebuild(this);
            TunedMusicWidgetProvider.refreshAllWidgets(this);
            MainActivity.notifyStateChanged();
            if (wasCalibrating) {
                Toast.makeText(this, "Auto-aligned " + foundCount[0] + " widget(s)!", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void scanForWidgets(AccessibilityNodeInfo node, int screenW, int screenH, int[] foundCount) {
        if (node == null) {
            return;
        }

        CharSequence desc = node.getContentDescription();
        String viewId = node.getViewIdResourceName();
        boolean isHyperOsContainer = "com.miui.home:id/widget_container".equals(viewId)
                && desc != null
                && (desc.toString().contains("Tuned Widgets")
                || desc.toString().contains("Music —")
                || desc.toString().contains("Time —")
                || desc.toString().contains("Calendar —"));
        boolean isInnerArtNode = desc != null
                && ("Blurred Album Art".contentEquals(desc) || "Tuned Glass Backdrop".contentEquals(desc));

        if (isHyperOsContainer || isInnerArtNode) {
            Rect r = new Rect();
            node.getBoundsInScreen(r);
            if (r.width() >= screenW * 0.25f && r.height() >= 80 && r.left >= 0 && r.top >= 0
                    && r.right <= screenW + 16 && r.bottom <= screenH + 16) {
                float aspect = (float) r.height() / (float) Math.max(1, r.width());
                if (aspect < 0.30f) {
                    saveIfChanged(AppPrefs.STYLE_MINIMAL_PILL, r, screenW, screenH, foundCount);
                    saveIfChanged(AppPrefs.STYLE_TIME_PILL, r, screenW, screenH, foundCount);
                    saveIfChanged(AppPrefs.STYLE_CALENDAR_WEEK, r, screenW, screenH, foundCount);
                } else if (aspect > 0.72f) {
                    saveIfChanged(AppPrefs.STYLE_ANALOG_CLOCK, r, screenW, screenH, foundCount);
                    saveIfChanged(AppPrefs.STYLE_CALENDAR_TODAY, r, screenW, screenH, foundCount);
                } else {
                    saveIfChanged(AppPrefs.STYLE_VINYL_DISC, r, screenW, screenH, foundCount);
                    saveIfChanged(AppPrefs.STYLE_WIDE_GLASS, r, screenW, screenH, foundCount);
                    saveIfChanged(AppPrefs.STYLE_DIGITAL_CLOCK, r, screenW, screenH, foundCount);
                    saveIfChanged(AppPrefs.STYLE_CALENDAR_MONTH, r, screenW, screenH, foundCount);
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

    private void saveIfChanged(int style, Rect r, int screenW, int screenH, int[] foundCount) {
        int[] prev = AppPrefs.getStyleBounds(this, style);
        if (prev == null
                || Math.abs(prev[0] - r.left) > 4
                || Math.abs(prev[1] - r.top) > 4
                || Math.abs(prev[2] - r.right) > 4
                || Math.abs(prev[3] - r.bottom) > 4) {
            AppPrefs.saveStyleBounds(this, style, r.left, r.top, r.right, r.bottom);
            int maxY = Math.max(1, screenH - r.height());
            int maxX = Math.max(1, screenW - r.width());
            AppPrefs.setWallpaperOffsetX(this, Math.round((r.left / (float) maxX) * 100f));
            AppPrefs.setWallpaperOffsetY(this, Math.round((r.top / (float) maxY) * 100f));
            foundCount[0]++;
        }
    }

    @Override
    public void onInterrupt() {
    }
}
