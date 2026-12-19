package com.tarek.tunedwidgets;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;

import java.util.ArrayList;
import java.util.List;

public final class AppPrefs {

    public static final String PREFS_NAME = "tuned_widgets_prefs";
    public static final String KEY_TARGET_PACKAGE = "target_package";
    public static final String TARGET_AUTO = "";

    public static final String[] KNOWN_MUSIC_PACKAGES = new String[]{
            "app.morphe.android.apps.youtube.music",
            "app.revanced.android.apps.youtube.music",
            "com.google.android.apps.youtube.music",
            "vanced.android.apps.youtube.music",
            "com.spotify.music",
            "deezer.android.app",
            "com.soundcloud.android",
            "com.aspiro.tidal",
            "com.apple.android.music",
            "com.anghami"
    };

    public static final class AppOption {
        public final String packageName;
        public final String label;

        public AppOption(String packageName, String label) {
            this.packageName = packageName;
            this.label = label;
        }
    }

    private AppPrefs() {
    }

    public static String getTargetPackage(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getString(KEY_TARGET_PACKAGE, TARGET_AUTO);
    }

    public static void setTargetPackage(Context context, String packageName) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putString(KEY_TARGET_PACKAGE, packageName == null ? TARGET_AUTO : packageName).apply();
    }

    public static String getAppDisplayLabel(Context context, String packageName) {
        if (packageName == null || packageName.isEmpty()) {
            return "Auto (Any Playing App)";
        }
        String suffix = "";
        if ("app.morphe.android.apps.youtube.music".equals(packageName)) {
            suffix = " (Morphe)";
        } else if ("app.revanced.android.apps.youtube.music".equals(packageName)) {
            suffix = " (ReVanced)";
        } else if ("com.google.android.apps.youtube.music".equals(packageName)) {
            suffix = " (Official)";
        }
        try {
            PackageManager pm = context.getPackageManager();
            ApplicationInfo info = pm.getApplicationInfo(packageName, 0);
            CharSequence label = pm.getApplicationLabel(info);
            return label.toString() + suffix;
        } catch (PackageManager.NameNotFoundException e) {
            return packageName;
        }
    }

    public static List<AppOption> getAvailableMusicApps(Context context) {
        List<AppOption> options = new ArrayList<>();
        options.add(new AppOption(TARGET_AUTO, "Auto (Any Playing App)"));

        PackageManager pm = context.getPackageManager();
        for (String pkg : KNOWN_MUSIC_PACKAGES) {
            if (pm.getLaunchIntentForPackage(pkg) != null) {
                options.add(new AppOption(pkg, getAppDisplayLabel(context, pkg)));
            }
        }
        return options;
    }
}
