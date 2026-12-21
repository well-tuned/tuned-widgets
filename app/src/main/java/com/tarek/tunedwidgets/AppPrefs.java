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
    public static final String KEY_WIDGET_STYLE = "widget_style";
    public static final String KEY_ACCENT_MODE = "accent_mode";
    public static final String KEY_BLUR_STRENGTH = "blur_strength";
    public static final String KEY_BLUR_RADIUS = "blur_radius";
    public static final String KEY_GLASS_REFRACTION = "glass_refraction";
    public static final String KEY_GLASS_DISPERSION = "glass_dispersion";
    public static final String KEY_GLASS_TINT = "glass_tint";
    public static final String KEY_GLASS_MATERIAL = "glass_material"; // 0=Regular, 1=Clear
    public static final String KEY_BACKDROP_MODE = "backdrop_mode";
    public static final String KEY_VCLOCK_FONT = "vclock_font";
    public static final String KEY_VCLOCK_STYLE = "vclock_style";
    public static final String KEY_VCLOCK_SIZE = "vclock_size";
    public static final String KEY_VCLOCK_GAP = "vclock_gap";
    public static final String KEY_VCLOCK_OPACITY = "vclock_opacity";
    public static final String KEY_HCLOCK_SIZE = "hclock_size";
    public static final String KEY_HCLOCK_SPACING = "hclock_spacing";
    public static final String KEY_HCLOCK_OPACITY = "hclock_opacity";
    public static final String KEY_MUSIC_BAR_STYLE = "music_bar_style";

    public static final int VCLOCK_FONT_SANS_BLACK = 0;
    public static final int VCLOCK_FONT_CONDENSED = 1;
    public static final int VCLOCK_FONT_SERIF = 2;
    public static final int VCLOCK_FONT_MONO = 3;
    public static final int VCLOCK_FONT_LIGHT = 4;

    public static final String[] VCLOCK_FONT_LABELS = new String[]{
            "Sans Black",
            "Tall Condensed",
            "Classic Serif",
            "Tech Mono",
            "Light Clean"
    };

    public static final int VCLOCK_STYLE_GLASS = 0;
    public static final int VCLOCK_STYLE_OUTLINE = 1;
    public static final int VCLOCK_STYLE_SOLID_LIGHT = 2;
    public static final int VCLOCK_STYLE_ACCENT_GLOW = 3;

    public static final String[] VCLOCK_STYLE_LABELS = new String[]{
            "Liquid Glass",
            "Outline Glass",
            "Frosted Light",
            "Accent Glow"
    };

    public static final int BAR_STYLE_GLOW_PILL = 0;
    public static final int BAR_STYLE_WAVEFORM = 1;
    public static final int BAR_STYLE_MINIMAL = 2;
    public static final int BAR_STYLE_SEGMENTED = 3;
    public static final int BAR_STYLE_AURORA_WAVE = 4;
    public static final int BAR_STYLE_SQUIGGLY = 5;

    public static final String[] BAR_STYLE_LABELS = new String[]{
            "Glow Pill",
            "Waveform Bars",
            "Minimal Line",
            "Segmented Pills",
            "Aurora Wave",
            "Squiggly Wave"
    };
    public static final String KEY_WALLPAPER_OFFSET_Y = "wallpaper_offset_y"; // 0..100 (% of screen height)
    public static final String KEY_WALLPAPER_OFFSET_X = "wallpaper_offset_x"; // 0..100 (% of screen width)
    public static final String KEY_SELECTED_CATEGORY = "selected_category";

    public static final int BACKDROP_ALBUM = 0;
    public static final int BACKDROP_LIQUID_GLASS = 1;
    public static final int MATERIAL_REGULAR = 0;
    public static final int MATERIAL_CLEAR = 1;

    public static final int CATEGORY_ALL = 0;
    public static final int CATEGORY_MUSIC = 1;
    public static final int CATEGORY_TIME = 2;
    public static final int CATEGORY_CALENDAR = 3;

    public static final String TARGET_AUTO = "";

    // Music widgets
    public static final int STYLE_VINYL_DISC = 0;
    public static final int STYLE_WIDE_GLASS = 1;
    public static final int STYLE_MINIMAL_PILL = 2;

    // Time widgets
    public static final int STYLE_DIGITAL_CLOCK = 3;
    public static final int STYLE_ANALOG_CLOCK = 4;
    public static final int STYLE_TIME_PILL = 5;

    // Calendar widgets
    public static final int STYLE_CALENDAR_TODAY = 6;
    public static final int STYLE_CALENDAR_MONTH = 7;
    public static final int STYLE_CALENDAR_WEEK = 8;

    // True iOS-inspired neutral & glass accent palette (no heavy purple tint)
    public static final int ACCENT_AUTO = 0;
    public static final int ACCENT_WHITE = 0xFFFFFFFF;
    public static final int ACCENT_ICE = 0xFFDCE8F8;
    public static final int ACCENT_SILVER = 0xFFC7CCD6;
    public static final int ACCENT_SKY = 0xFF64D2FF;
    public static final int ACCENT_MINT = 0xFF30D158;
    public static final int ACCENT_AMBER = 0xFFFFD60A;

    public static final int[] ACCENT_VALUES = new int[]{
            ACCENT_AUTO,
            ACCENT_WHITE,
            ACCENT_ICE,
            ACCENT_SILVER,
            ACCENT_SKY,
            ACCENT_MINT,
            ACCENT_AMBER
    };

    public static final String[] ACCENT_LABELS = new String[]{
            "Auto",
            "Pure Glass",
            "Ice Mist",
            "Titanium",
            "Sky Blue",
            "Mint",
            "Amber"
    };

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

    static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static String getTargetPackage(Context context) {
        return prefs(context).getString(KEY_TARGET_PACKAGE, TARGET_AUTO);
    }

    public static void setTargetPackage(Context context, String packageName) {
        prefs(context).edit().putString(KEY_TARGET_PACKAGE, packageName == null ? TARGET_AUTO : packageName).apply();
    }

    public static int getWidgetStyle(Context context) {
        return prefs(context).getInt(KEY_WIDGET_STYLE, STYLE_VINYL_DISC);
    }

    public static void setWidgetStyle(Context context, int style) {
        prefs(context).edit().putInt(KEY_WIDGET_STYLE, style).apply();
    }

    public static int getSelectedCategory(Context context) {
        return prefs(context).getInt(KEY_SELECTED_CATEGORY, CATEGORY_ALL);
    }

    public static void setSelectedCategory(Context context, int category) {
        prefs(context).edit().putInt(KEY_SELECTED_CATEGORY, category).apply();
    }

    public static int getAccentMode(Context context) {
        int val = prefs(context).getInt(KEY_ACCENT_MODE, ACCENT_WHITE);
        // Migrate legacy pink/purple defaults cleanly to neutral iOS glass white.
        if (val == 0xFFFF649B || val == 0xFFB388FF) {
            return ACCENT_WHITE;
        }
        return val;
    }

    public static void setAccentMode(Context context, int colorOrAuto) {
        prefs(context).edit().putInt(KEY_ACCENT_MODE, colorOrAuto).apply();
    }

    public static int getBlurStrength(Context context) {
        return prefs(context).getInt(KEY_BLUR_STRENGTH, 2); // 1=Soft, 2=Deep, 3=Heavy
    }

    public static void setBlurStrength(Context context, int strength) {
        prefs(context).edit().putInt(KEY_BLUR_STRENGTH, strength).apply();
    }

    public static int getBackdropMode(Context context) {
        return prefs(context).getInt(KEY_BACKDROP_MODE, BACKDROP_LIQUID_GLASS);
    }

    public static void setBackdropMode(Context context, int mode) {
        prefs(context).edit().putInt(KEY_BACKDROP_MODE, mode).apply();
    }

    public static int getBlurRadius(Context context) {
        return prefs(context).getInt(KEY_BLUR_RADIUS, 14); // 0..25
    }

    public static void setBlurRadius(Context context, int radius) {
        prefs(context).edit().putInt(KEY_BLUR_RADIUS, Math.max(0, Math.min(25, radius))).apply();
    }

    public static int getGlassRefraction(Context context) {
        return prefs(context).getInt(KEY_GLASS_REFRACTION, 70); // 0..100
    }

    public static void setGlassRefraction(Context context, int value) {
        prefs(context).edit().putInt(KEY_GLASS_REFRACTION, Math.max(0, Math.min(100, value))).apply();
    }

    public static int getGlassDispersion(Context context) {
        return prefs(context).getInt(KEY_GLASS_DISPERSION, 40); // 0..100
    }

    public static void setGlassDispersion(Context context, int value) {
        prefs(context).edit().putInt(KEY_GLASS_DISPERSION, Math.max(0, Math.min(100, value))).apply();
    }

    public static int getGlassTint(Context context) {
        return prefs(context).getInt(KEY_GLASS_TINT, 24); // 0..100
    }

    public static void setGlassTint(Context context, int value) {
        prefs(context).edit().putInt(KEY_GLASS_TINT, Math.max(0, Math.min(100, value))).apply();
    }

    public static int getGlassMaterial(Context context) {
        return prefs(context).getInt(KEY_GLASS_MATERIAL, MATERIAL_CLEAR);
    }

    public static void setGlassMaterial(Context context, int material) {
        prefs(context).edit().putInt(KEY_GLASS_MATERIAL, material).apply();
    }

    public static int getWallpaperOffsetY(Context context) {
        return prefs(context).getInt(KEY_WALLPAPER_OFFSET_Y, 50); // 0=Top, 50=Center, 100=Bottom
    }

    public static void setWallpaperOffsetY(Context context, int percent) {
        prefs(context).edit().putInt(KEY_WALLPAPER_OFFSET_Y, Math.max(0, Math.min(100, percent))).apply();
    }

    public static int getWallpaperOffsetX(Context context) {
        return prefs(context).getInt(KEY_WALLPAPER_OFFSET_X, 50); // 0=Left, 50=Center, 100=Right
    }

    public static void setWallpaperOffsetX(Context context, int percent) {
        prefs(context).edit().putInt(KEY_WALLPAPER_OFFSET_X, Math.max(0, Math.min(100, percent))).apply();
    }

    public static int getVClockFont(Context context) {
        return prefs(context).getInt(KEY_VCLOCK_FONT, VCLOCK_FONT_CONDENSED);
    }

    public static void setVClockFont(Context context, int font) {
        prefs(context).edit().putInt(KEY_VCLOCK_FONT, font).apply();
    }

    public static int getVClockStyle(Context context) {
        return prefs(context).getInt(KEY_VCLOCK_STYLE, VCLOCK_STYLE_GLASS);
    }

    public static void setVClockStyle(Context context, int style) {
        prefs(context).edit().putInt(KEY_VCLOCK_STYLE, style).apply();
    }

    public static int getVClockSize(Context context) {
        return prefs(context).getInt(KEY_VCLOCK_SIZE, 100);
    }

    public static void setVClockSize(Context context, int percent) {
        prefs(context).edit().putInt(KEY_VCLOCK_SIZE, Math.max(60, Math.min(130, percent))).apply();
    }

    public static int getVClockGap(Context context) {
        return prefs(context).getInt(KEY_VCLOCK_GAP, 8);
    }

    public static void setVClockGap(Context context, int percent) {
        prefs(context).edit().putInt(KEY_VCLOCK_GAP, Math.max(2, Math.min(24, percent))).apply();
    }

    public static int getVClockOpacity(Context context) {
        return prefs(context).getInt(KEY_VCLOCK_OPACITY, 100);
    }

    public static void setVClockOpacity(Context context, int percent) {
        prefs(context).edit().putInt(KEY_VCLOCK_OPACITY, Math.max(10, Math.min(100, percent))).apply();
    }

    public static int getHClockSize(Context context) {
        return prefs(context).getInt(KEY_HCLOCK_SIZE, 100);
    }

    public static void setHClockSize(Context context, int percent) {
        prefs(context).edit().putInt(KEY_HCLOCK_SIZE, Math.max(60, Math.min(130, percent))).apply();
    }

    public static int getHClockSpacing(Context context) {
        return prefs(context).getInt(KEY_HCLOCK_SPACING, 16);
    }

    public static void setHClockSpacing(Context context, int percent) {
        prefs(context).edit().putInt(KEY_HCLOCK_SPACING, Math.max(0, Math.min(30, percent))).apply();
    }

    public static int getHClockOpacity(Context context) {
        return prefs(context).getInt(KEY_HCLOCK_OPACITY, 100);
    }

    public static void setHClockOpacity(Context context, int percent) {
        prefs(context).edit().putInt(KEY_HCLOCK_OPACITY, Math.max(10, Math.min(100, percent))).apply();
    }

    public static int getMusicBarStyle(Context context) {
        return prefs(context).getInt(KEY_MUSIC_BAR_STYLE, BAR_STYLE_GLOW_PILL);
    }

    public static void setMusicBarStyle(Context context, int style) {
        prefs(context).edit().putInt(KEY_MUSIC_BAR_STYLE, style).apply();
    }

    public static void saveStyleBounds(Context context, int style, int left, int top, int right, int bottom) {
        prefs(context).edit()
                .putString("style_bounds_" + style, left + "," + top + "," + right + "," + bottom)
                .apply();
    }

    public static int[] getStyleBounds(Context context, int style) {
        String raw = prefs(context).getString("style_bounds_" + style, null);
        if (raw == null || raw.isEmpty()) {
            return null;
        }
        String[] parts = raw.split(",");
        if (parts.length != 4) {
            return null;
        }
        try {
            return new int[]{
                    Integer.parseInt(parts[0]),
                    Integer.parseInt(parts[1]),
                    Integer.parseInt(parts[2]),
                    Integer.parseInt(parts[3])
            };
        } catch (Exception e) {
            return null;
        }
    }

    public static void saveWidgetBounds(Context context, int appWidgetId, int left, int top, int right, int bottom) {
        prefs(context).edit()
                .putString("bounds_" + appWidgetId, left + "," + top + "," + right + "," + bottom)
                .apply();
    }

    public static int[] getWidgetBounds(Context context, int appWidgetId) {
        String raw = prefs(context).getString("bounds_" + appWidgetId, null);
        if (raw == null || raw.isEmpty()) {
            return null;
        }
        String[] parts = raw.split(",");
        if (parts.length != 4) {
            return null;
        }
        try {
            return new int[]{
                    Integer.parseInt(parts[0]),
                    Integer.parseInt(parts[1]),
                    Integer.parseInt(parts[2]),
                    Integer.parseInt(parts[3])
            };
        } catch (Exception e) {
            return null;
        }
    }

    public static String getStyleLabel(int style) {
        switch (style) {
            case STYLE_WIDE_GLASS:
                return "Wide Glass Bar";
            case STYLE_MINIMAL_PILL:
                return "Minimal Pill";
            case STYLE_DIGITAL_CLOCK:
                return "Digital Glass Clock";
            case STYLE_ANALOG_CLOCK:
                return "Analog Glass Dial";
            case STYLE_TIME_PILL:
                return "Minimal Time Pill";
            case STYLE_CALENDAR_TODAY:
                return "Today Glass Card";
            case STYLE_CALENDAR_MONTH:
                return "Month Glass Grid";
            case STYLE_CALENDAR_WEEK:
                return "Week Glass Strip";
            default:
                return "Vinyl Disc";
        }
    }

    public static String getAccentLabel(int accentMode) {
        for (int i = 0; i < ACCENT_VALUES.length; i++) {
            if (ACCENT_VALUES[i] == accentMode) {
                return ACCENT_LABELS[i];
            }
        }
        return "Pure Glass";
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
