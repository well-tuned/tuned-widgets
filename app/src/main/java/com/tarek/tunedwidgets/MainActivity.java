package com.tarek.tunedwidgets;

import android.app.Activity;
import android.app.AlertDialog;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.lang.ref.WeakReference;
import java.util.Calendar;
import java.util.List;

public class MainActivity extends Activity {

    private static WeakReference<MainActivity> currentActivity = new WeakReference<>(null);

    private TextView statusText;
    private Button selectAppBtn;
    private Button selectColorBtn;
    private Button selectBlurBtn;
    private Button selectBackdropBtn;
    private Button grantPermissionBtn;
    private Button openAppBtn;

    private Button tabAll;
    private Button tabMusic;
    private Button tabTime;
    private Button tabCalendar;

    private View sectionMusic;
    private View sectionTime;
    private View sectionCalendar;

    private View previewVinylCompact;
    private View previewVinyl;
    private View previewWide;
    private View previewPill;
    private View previewDigitalClock;
    private View previewAnalogClock;
    private View previewTimePill;
    private View previewGlassClockH;
    private View previewGlassClockV;
    private View previewCalToday;
    private View previewCalMonth;
    private View previewCalSquare;
    private View previewCalWeek;

    public static void notifyStateChanged() {
        MainActivity activity = currentActivity.get();
        if (activity != null) {
            activity.runOnUiThread(activity::updateUI);
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        currentActivity = new WeakReference<>(this);

        statusText = findViewById(R.id.status_text);
        selectAppBtn = findViewById(R.id.btn_select_app);
        selectColorBtn = findViewById(R.id.btn_select_color);
        selectBlurBtn = findViewById(R.id.btn_select_blur);
        selectBackdropBtn = findViewById(R.id.btn_select_backdrop);
        grantPermissionBtn = findViewById(R.id.btn_grant_permission);
        openAppBtn = findViewById(R.id.btn_open_ytm);

        tabAll = findViewById(R.id.tab_all);
        tabMusic = findViewById(R.id.tab_music);
        tabTime = findViewById(R.id.tab_time);
        tabCalendar = findViewById(R.id.tab_calendar);

        sectionMusic = findViewById(R.id.section_music);
        sectionTime = findViewById(R.id.section_time);
        sectionCalendar = findViewById(R.id.section_calendar);

        previewVinylCompact = findViewById(R.id.preview_vinyl_compact);
        previewVinyl = findViewById(R.id.preview_vinyl);
        previewWide = findViewById(R.id.preview_wide);
        previewPill = findViewById(R.id.preview_pill);
        previewDigitalClock = findViewById(R.id.preview_digital_clock);
        previewAnalogClock = findViewById(R.id.preview_analog_clock);
        previewTimePill = findViewById(R.id.preview_time_pill);
        previewGlassClockH = findViewById(R.id.preview_glass_clock_h);
        previewGlassClockV = findViewById(R.id.preview_glass_clock_v);
        findViewById(R.id.btn_add_year).setOnClickListener(v -> pinWidget(YearWidgetProvider.class, "Year Progress"));
        findViewById(R.id.btn_add_month_progress).setOnClickListener(v -> pinWidget(MonthProgressWidgetProvider.class, "Month Progress"));
        findViewById(R.id.btn_add_world).setOnClickListener(v -> pinWidget(WorldWidgetProvider.class, "London · New York"));
        previewCalToday = findViewById(R.id.preview_calendar_today);
        previewCalMonth = findViewById(R.id.preview_calendar_month);
        previewCalSquare = findViewById(R.id.preview_calendar_square);
        previewCalWeek = findViewById(R.id.preview_calendar_week);

        // Category tabs
        tabAll.setOnClickListener(v -> selectCategory(AppPrefs.CATEGORY_ALL));
        tabMusic.setOnClickListener(v -> selectCategory(AppPrefs.CATEGORY_MUSIC));
        tabTime.setOnClickListener(v -> selectCategory(AppPrefs.CATEGORY_TIME));
        tabCalendar.setOnClickListener(v -> selectCategory(AppPrefs.CATEGORY_CALENDAR));

        // Music pin buttons & bar style settings
        findViewById(R.id.btn_settings_vinyl_compact_bar).setOnClickListener(v -> showMusicBarStylePicker());
        findViewById(R.id.btn_add_vinyl_compact).setOnClickListener(v -> pinWidget(VinylCompactWidgetProvider.class, "Music — Vinyl Disc (4×1)"));
        findViewById(R.id.btn_settings_vinyl_bar).setOnClickListener(v -> showMusicBarStylePicker());
        findViewById(R.id.btn_add_vinyl).setOnClickListener(v -> pinWidget(VinylDiscWidgetProvider.class, "Music — Vinyl Disc"));
        findViewById(R.id.btn_add_wide).setOnClickListener(v -> pinWidget(WideGlassWidgetProvider.class, "Music — Wide Glass Bar"));
        findViewById(R.id.btn_add_pill).setOnClickListener(v -> pinWidget(MinimalPillWidgetProvider.class, "Music — Minimal Pill"));

        // Time pin buttons
        findViewById(R.id.btn_settings_glass_clock_h).setOnClickListener(v -> showHorizontalClockSettings());
        findViewById(R.id.btn_add_glass_clock_h).setOnClickListener(v -> pinWidget(GlassClockHorizontalWidgetProvider.class, "Time — Glass Digits (Horizontal)"));
        findViewById(R.id.btn_settings_glass_clock_v).setOnClickListener(v -> showVerticalClockSettings());
        findViewById(R.id.btn_add_glass_clock_v).setOnClickListener(v -> pinWidget(GlassClockVerticalWidgetProvider.class, "Time — Glass Digits (Vertical)"));
        findViewById(R.id.btn_add_digital_clock).setOnClickListener(v -> pinWidget(DigitalClockWidgetProvider.class, "Time — Digital Glass"));
        findViewById(R.id.btn_add_analog_clock).setOnClickListener(v -> pinWidget(AnalogClockWidgetProvider.class, "Time — Analog Glass"));
        findViewById(R.id.btn_add_time_pill).setOnClickListener(v -> pinWidget(TimePillWidgetProvider.class, "Time — Minimal Pill"));

        // Calendar pin buttons
        findViewById(R.id.btn_add_cal_square).setOnClickListener(v -> pinWidget(CalendarSquareWidgetProvider.class, "Calendar — Month Square (Sat)"));
        findViewById(R.id.btn_add_cal_month).setOnClickListener(v -> pinWidget(CalendarMonthWidgetProvider.class, "Calendar — Month Grid"));
        findViewById(R.id.btn_add_cal_today).setOnClickListener(v -> pinWidget(CalendarTodayWidgetProvider.class, "Calendar — Today Card"));
        findViewById(R.id.btn_add_cal_week).setOnClickListener(v -> pinWidget(CalendarWeekWidgetProvider.class, "Calendar — Week Strip"));

        selectAppBtn.setOnClickListener(v -> showTargetAppPicker());
        selectColorBtn.setOnClickListener(v -> showColorPicker());
        selectBlurBtn.setOnClickListener(v -> showBlurPicker());
        selectBackdropBtn.setOnClickListener(v -> toggleBackdropMode());

        grantPermissionBtn.setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        );

        openAppBtn.setOnClickListener(v -> MediaNotificationListener.openTargetApp(this));
        findViewById(R.id.btn_check_update).setOnClickListener(v -> AppUpdater.checkForUpdates(this));

        applyCategoryUI(AppPrefs.getSelectedCategory(this));
    }

    private void selectCategory(int category) {
        AppPrefs.setSelectedCategory(this, category);
        applyCategoryUI(category);
    }

    private void applyCategoryUI(int category) {
        styleTab(tabAll, category == AppPrefs.CATEGORY_ALL);
        styleTab(tabMusic, category == AppPrefs.CATEGORY_MUSIC);
        styleTab(tabTime, category == AppPrefs.CATEGORY_TIME);
        styleTab(tabCalendar, category == AppPrefs.CATEGORY_CALENDAR);

        sectionTime.setVisibility(category == AppPrefs.CATEGORY_ALL || category == AppPrefs.CATEGORY_TIME ? View.VISIBLE : View.GONE);
        sectionCalendar.setVisibility(category == AppPrefs.CATEGORY_ALL || category == AppPrefs.CATEGORY_CALENDAR ? View.VISIBLE : View.GONE);
        sectionMusic.setVisibility(category == AppPrefs.CATEGORY_ALL || category == AppPrefs.CATEGORY_MUSIC ? View.VISIBLE : View.GONE);
    }

    private void styleTab(Button btn, boolean active) {
        btn.setBackgroundResource(active ? R.drawable.tab_active_bg : R.drawable.tab_inactive_bg);
        btn.setTextColor(active ? 0xFF0D0F14 : 0xD9FFFFFF);
        btn.setTypeface(null, active ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
    }

    private void pinWidget(Class<?> providerClass, String label) {
        AppWidgetManager manager = AppWidgetManager.getInstance(this);
        ComponentName provider = new ComponentName(this, providerClass);
        if (manager != null && manager.isRequestPinAppWidgetSupported()) {
            manager.requestPinAppWidget(provider, null, null);
        } else {
            Toast.makeText(this, "Add '" + label + "' from your home screen widgets picker", Toast.LENGTH_LONG).show();
        }
    }

    private void showTargetAppPicker() {
        List<AppPrefs.AppOption> options = AppPrefs.getAvailableMusicApps(this);
        String current = AppPrefs.getTargetPackage(this);
        String[] labels = new String[options.size()];
        int checkedItem = 0;

        for (int i = 0; i < options.size(); i++) {
            labels[i] = options.get(i).label;
            if (options.get(i).packageName.equals(current)) {
                checkedItem = i;
            }
        }

        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Choose Linked Music App")
                .setSingleChoiceItems(labels, checkedItem, (dialog, which) -> {
                    AppPrefs.AppOption selected = options.get(which);
                    AppPrefs.setTargetPackage(this, selected.packageName);
                    MediaNotificationListener.requestRefresh(this);
                    TunedMusicWidgetProvider.refreshAllWidgets(this);
                    updateUI();
                    dialog.dismiss();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showVerticalClockSettings() {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        container.setPadding(pad, pad / 2, pad, pad / 2);

        ImageView preview = new ImageView(this);
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        preview.setPadding(0, 0, 0, pad / 2);
        container.addView(preview, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (int) (136 * getResources().getDisplayMetrics().density)
        ));

        Runnable refreshPreview = () -> {
            Calendar now = Calendar.getInstance();
            String[] lines = TunedGlassWidgets.getClockLines(this, now, true);
            preview.setImageBitmap(MediaState.buildGlassClockBitmap(this, TunedGlassWidgets.CLOCK_GLASS_VERTICAL, 420, 420, lines, true));
            preview.setImageAlpha(Math.round(AppPrefs.getVClockOpacity(this) * 2.55f));
        };
        refreshPreview.run();

        TextView fontTitle = makeLabel("Digit Font");
        container.addView(fontTitle);
        Button fontBtn = new Button(this);
        fontBtn.setAllCaps(false);
        fontBtn.setText("Font: " + AppPrefs.VCLOCK_FONT_LABELS[Math.max(0, Math.min(AppPrefs.VCLOCK_FONT_LABELS.length - 1, AppPrefs.getVClockFont(this)))]);
        fontBtn.setOnClickListener(v -> {
            new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                    .setTitle("Vertical Clock Font")
                    .setSingleChoiceItems(AppPrefs.VCLOCK_FONT_LABELS, AppPrefs.getVClockFont(this), (d, which) -> {
                        AppPrefs.setVClockFont(this, which);
                        fontBtn.setText("Font: " + AppPrefs.VCLOCK_FONT_LABELS[which]);
                        preview.removeCallbacks(refreshPreview);
                        preview.postOnAnimation(refreshPreview);
                        d.dismiss();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });
        container.addView(fontBtn);

        TextView styleTitle = makeLabel("Clock Visual Style");
        container.addView(styleTitle);
        Button styleBtn = new Button(this);
        styleBtn.setAllCaps(false);
        styleBtn.setText("Style: " + AppPrefs.VCLOCK_STYLE_LABELS[Math.max(0, Math.min(AppPrefs.VCLOCK_STYLE_LABELS.length - 1, AppPrefs.getVClockStyle(this)))]);
        styleBtn.setOnClickListener(v -> {
            new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                    .setTitle("Vertical Clock Style")
                    .setSingleChoiceItems(AppPrefs.VCLOCK_STYLE_LABELS, AppPrefs.getVClockStyle(this), (d, which) -> {
                        AppPrefs.setVClockStyle(this, which);
                        styleBtn.setText("Style: " + AppPrefs.VCLOCK_STYLE_LABELS[which]);
                        preview.removeCallbacks(refreshPreview);
                        preview.postOnAnimation(refreshPreview);
                        d.dismiss();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });
        container.addView(styleBtn);

        int currentSize = AppPrefs.getVClockSize(this);
        TextView sizeLabel = makeLabel("Digit Size: " + currentSize + "%");
        SeekBar sizeBar = new SeekBar(this);
        sizeBar.setProgressTintList(android.content.res.ColorStateList.valueOf(0xff409cff));
        sizeBar.setThumbTintList(android.content.res.ColorStateList.valueOf(0xffffffff));
        sizeBar.setMax(70); // 60% .. 130%
        sizeBar.setProgress(Math.max(0, Math.min(70, currentSize - 60)));
        sizeBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int pct = 60 + progress;
                sizeLabel.setText("Digit Size: " + pct + "%");
                AppPrefs.setVClockSize(MainActivity.this, pct);
                preview.removeCallbacks(refreshPreview);
                preview.postOnAnimation(refreshPreview);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });
        container.addView(sizeLabel);
        container.addView(sizeBar);

        int currentGap = AppPrefs.getVClockGap(this);
        TextView gapLabel = makeLabel("Line Gap: " + currentGap + "%");
        SeekBar gapBar = new SeekBar(this);
        gapBar.setProgressTintList(android.content.res.ColorStateList.valueOf(0xff409cff));
        gapBar.setThumbTintList(android.content.res.ColorStateList.valueOf(0xffffffff));
        gapBar.setMax(22); // 2% .. 24%
        gapBar.setProgress(Math.max(0, Math.min(22, currentGap - 2)));
        gapBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int pct = 2 + progress;
                gapLabel.setText("Line Gap: " + pct + "%");
                AppPrefs.setVClockGap(MainActivity.this, pct);
                preview.removeCallbacks(refreshPreview);
                preview.postOnAnimation(refreshPreview);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });
        container.addView(gapLabel);
        container.addView(gapBar);

        int currentOpacity = AppPrefs.getVClockOpacity(this);
        TextView opacityLabel = makeLabel("Clock Opacity: " + currentOpacity + "%");
        SeekBar opacityBar = new SeekBar(this);
        opacityBar.setProgressTintList(android.content.res.ColorStateList.valueOf(0xff409cff));
        opacityBar.setThumbTintList(android.content.res.ColorStateList.valueOf(0xffffffff));
        opacityBar.setMax(90); // 10% .. 100%
        opacityBar.setProgress(Math.max(0, Math.min(90, currentOpacity - 10)));
        opacityBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int pct = 10 + progress;
                opacityLabel.setText("Clock Opacity: " + pct + "%");
                AppPrefs.setVClockOpacity(MainActivity.this, pct);
                preview.setImageAlpha(Math.round(pct * 2.55f));
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });
        container.addView(opacityLabel);
        container.addView(opacityBar);

        android.widget.ScrollView scroll = new android.widget.ScrollView(this);
        scroll.addView(container);

        AlertDialog dialog = new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Vertical Clock Settings")
                .setView(scroll)
                .setPositiveButton("Done", null)
                .create();
        dialog.setOnDismissListener(d -> {
            preview.removeCallbacks(refreshPreview);
            applyGlassChange();
        });
        dialog.show();
    }

    private void showHorizontalClockSettings() {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        container.setPadding(pad, pad / 2, pad, pad / 2);

        ImageView preview = new ImageView(this);
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        preview.setPadding(0, 0, 0, pad / 2);
        container.addView(preview, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (int) (110 * getResources().getDisplayMetrics().density)
        ));

        Runnable refreshPreview = () -> {
            Calendar now = Calendar.getInstance();
            String[] lines = TunedGlassWidgets.getClockLines(this, now, false);
            preview.setImageBitmap(MediaState.buildGlassClockBitmap(this, TunedGlassWidgets.CLOCK_GLASS_HORIZONTAL, 640, 240, lines, true));
            preview.setImageAlpha(Math.round(AppPrefs.getHClockOpacity(this) * 2.55f));
        };
        refreshPreview.run();

        int currentSize = AppPrefs.getHClockSize(this);
        TextView sizeLabel = makeLabel("Digit Size: " + currentSize + "%");
        SeekBar sizeBar = new SeekBar(this);
        sizeBar.setProgressTintList(android.content.res.ColorStateList.valueOf(0xff409cff));
        sizeBar.setThumbTintList(android.content.res.ColorStateList.valueOf(0xffffffff));
        sizeBar.setMax(70); // 60% .. 130%
        sizeBar.setProgress(Math.max(0, Math.min(70, currentSize - 60)));
        sizeBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int pct = 60 + progress;
                sizeLabel.setText("Digit Size: " + pct + "%");
                AppPrefs.setHClockSize(MainActivity.this, pct);
                preview.removeCallbacks(refreshPreview);
                preview.postOnAnimation(refreshPreview);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });
        container.addView(sizeLabel);
        container.addView(sizeBar);

        addSlider(container, "Digit Spacing", 30, AppPrefs.getHClockSpacing(this), "%", val -> {
            AppPrefs.setHClockSpacing(this, val);
            preview.removeCallbacks(refreshPreview);
            preview.postOnAnimation(refreshPreview);
        });

        int currentHOpacity = AppPrefs.getHClockOpacity(this);
        TextView hOpacityLabel = makeLabel("Clock Opacity: " + currentHOpacity + "%");
        SeekBar hOpacityBar = new SeekBar(this);
        hOpacityBar.setProgressTintList(android.content.res.ColorStateList.valueOf(0xff409cff));
        hOpacityBar.setThumbTintList(android.content.res.ColorStateList.valueOf(0xffffffff));
        hOpacityBar.setMax(90); // 10% .. 100%
        hOpacityBar.setProgress(Math.max(0, Math.min(90, currentHOpacity - 10)));
        hOpacityBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int pct = 10 + progress;
                hOpacityLabel.setText("Clock Opacity: " + pct + "%");
                AppPrefs.setHClockOpacity(MainActivity.this, pct);
                preview.setImageAlpha(Math.round(pct * 2.55f));
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });
        container.addView(hOpacityLabel);
        container.addView(hOpacityBar);

        AlertDialog dialog = new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Horizontal Clock Size")
                .setView(container)
                .setPositiveButton("Done", null)
                .create();
        dialog.setOnDismissListener(d -> {
            preview.removeCallbacks(refreshPreview);
            applyGlassChange();
        });
        dialog.show();
    }

    private void showMusicBarStylePicker() {
        int current = AppPrefs.getMusicBarStyle(this);
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Progress Bar Style")
                .setSingleChoiceItems(AppPrefs.BAR_STYLE_LABELS, current, (dialog, which) -> {
                    AppPrefs.setMusicBarStyle(this, which);
                    TunedMusicWidgetProvider.refreshAllWidgets(this);
                    updateUI();
                    dialog.dismiss();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showColorPicker() {
        int current = AppPrefs.getAccentMode(this);
        int checkedItem = 0;
        for (int i = 0; i < AppPrefs.ACCENT_VALUES.length; i++) {
            if (AppPrefs.ACCENT_VALUES[i] == current) {
                checkedItem = i;
                break;
            }
        }

        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Glass Tint & Accent")
                .setSingleChoiceItems(AppPrefs.ACCENT_LABELS, checkedItem, (dialog, which) -> {
                    AppPrefs.setAccentMode(this, AppPrefs.ACCENT_VALUES[which]);
                    applyGlassChange();
                    dialog.dismiss();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void toggleBackdropMode() {
        int current = AppPrefs.getBackdropMode(this);
        if (current == AppPrefs.BACKDROP_ALBUM) {
            boolean loaded = MediaState.loadWallpaperFromProvider(this);
            if (!loaded) {
                Toast.makeText(this, "Using pure iOS glass — open Tuned WallpaperManager to link a live wallpaper", Toast.LENGTH_LONG).show();
            }
            AppPrefs.setBackdropMode(this, AppPrefs.BACKDROP_LIQUID_GLASS);
        } else {
            AppPrefs.setBackdropMode(this, AppPrefs.BACKDROP_ALBUM);
        }
        applyGlassChange();
    }

    private void showBlurPicker() {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        container.setPadding(pad, pad / 2, pad, pad / 2);

        LinearLayout presets = new LinearLayout(this);
        String[] names = {"Crystal", "Frost", "Smoke"};
        int[][] values = {{1, 70, 30, 5, 132, 4, 32}, {9, 34, 12, 38, 115, 10, 22}, {4, 54, 20, 8, 85, 40, 38}};
        for (int index = 0; index < names.length; index++) {
            Button preset = new Button(this);
            preset.setText(names[index]);
            preset.setTextSize(13);
            preset.setAllCaps(false);
            preset.setTextColor(0xffefeff4);
            preset.setBackgroundResource(R.drawable.btn_secondary_bg);
            int[] settings = values[index];
            preset.setOnClickListener(v -> {
                int slider = 0;
                for (int child = 0; child < container.getChildCount(); child++) {
                    if (!(container.getChildAt(child) instanceof SeekBar)) continue;
                    SeekBar bar = (SeekBar) container.getChildAt(child);
                    if (slider != 4 && slider < 8) {
                        bar.setProgress(settings[slider < 4 ? slider : slider - 1]);
                    }
                    slider++;
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, pad * 2, 1);
            lp.setMargins(4, 0, 4, 0);
            presets.addView(preset, lp);
        }
        container.addView(presets);
        TextView materialLabel = makeLabel("Material: " + (AppPrefs.getGlassMaterial(this) == AppPrefs.MATERIAL_CLEAR ? "Clear Glass" : "Regular Frosted"));
        Button materialBtn = new Button(this);
        materialBtn.setAllCaps(false);
        materialBtn.setTextColor(0xFF0D0F14);
        materialBtn.setBackgroundResource(R.drawable.btn_primary_bg);
        materialBtn.setText(AppPrefs.getGlassMaterial(this) == AppPrefs.MATERIAL_CLEAR
                ? "Switch to Regular (Frosted)"
                : "Switch to Clear (Transparent)");
        materialBtn.setOnClickListener(v -> {
            int next = AppPrefs.getGlassMaterial(this) == AppPrefs.MATERIAL_CLEAR
                    ? AppPrefs.MATERIAL_REGULAR
                    : AppPrefs.MATERIAL_CLEAR;
            AppPrefs.setGlassMaterial(this, next);
            materialLabel.setText("Material: " + (next == AppPrefs.MATERIAL_CLEAR ? "Clear Glass" : "Regular Frosted"));
            materialBtn.setText(next == AppPrefs.MATERIAL_CLEAR
                    ? "Switch to Regular (Frosted)"
                    : "Switch to Clear (Transparent)");
            applyGlassChange();
        });
        container.addView(materialLabel);
        container.addView(materialBtn);

        addSlider(container, "Blur Radius", 25, AppPrefs.getBlurRadius(this), " px", val -> {
            AppPrefs.setBlurRadius(this, val);
            applyGlassChange();
        });
        addSlider(container, "Refraction", 100, AppPrefs.getGlassRefraction(this), "%", val -> {
            AppPrefs.setGlassRefraction(this, val);
            applyGlassChange();
        });
        addSlider(container, "Chromatic Dispersion", 100, AppPrefs.getGlassDispersion(this), "%", val -> {
            AppPrefs.setGlassDispersion(this, val);
            applyGlassChange();
        });
        addSlider(container, "Glass Frosting / Tint", 100, AppPrefs.getGlassTint(this), "%", val -> {
            AppPrefs.setGlassTint(this, val);
            applyGlassChange();
        });
        addSlider(container, "Wallpaper Y Position (Top → Bottom)", 100, AppPrefs.getWallpaperOffsetY(this), "%", val -> {
            AppPrefs.setWallpaperOffsetY(this, val);
            applyGlassChange();
        });

        opticalSlider(container, "Saturation", "saturation", 220, 120);
        opticalSlider(container, "Shadow", "shade", 70, 8);
        opticalSlider(container, "Lens width", "lens", 50, 28);
        addSlider(container, "Horizontal alignment", 100, AppPrefs.getWallpaperOffsetX(this), "%", val -> {
            AppPrefs.setWallpaperOffsetX(this, val);
            applyGlassChange();
        });
        opticalSlider(container, "Contrast", "contrast", 180, 100);
        opticalSlider(container, "Rim light", "rim", 150, 85);
        addSlider(container, "Light angle", 360, AppPrefs.prefs(this).getInt("angle", 45), "°", value -> {
            AppPrefs.prefs(this).edit().putInt("angle", value).apply();
            applyGlassChange();
        });
        opticalSlider(container, "Soft rim", "glow", 100, 24);
        opticalSlider(container, "Soft rim width", "width", 100, 30);
        Button autoAlignBtn = new Button(this);
        autoAlignBtn.setAllCaps(false);
        autoAlignBtn.setTextColor(0xFFFFFFFF);
        autoAlignBtn.setBackgroundResource(R.drawable.btn_secondary_bg);
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (int) (46 * getResources().getDisplayMetrics().density)
        );
        btnLp.topMargin = (int) (12 * getResources().getDisplayMetrics().density);
        boolean accessOn = WidgetBoundsAccessibilityService.isServiceEnabled(this);
        autoAlignBtn.setText(accessOn
                ? "Auto-Align Now (Go to Home Screen)"
                : "Enable Auto-Align (Accessibility)");
        autoAlignBtn.setOnClickListener(v -> {
            if (!WidgetBoundsAccessibilityService.isServiceEnabled(this)) {
                Toast.makeText(this, "Enable 'Tuned Widgets' in Accessibility, then open your Home Screen once", Toast.LENGTH_LONG).show();
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
            } else {
                WidgetBoundsAccessibilityService.requestCalibration();
                Toast.makeText(this, "Calibration active — go to your Home Screen now!", Toast.LENGTH_LONG).show();
                Intent home = new Intent(Intent.ACTION_MAIN);
                home.addCategory(Intent.CATEGORY_HOME);
                home.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(home);
            }
        });
        container.addView(autoAlignBtn, btnLp);

        Button alignBtn = new Button(this);
        alignBtn.setAllCaps(false);
        alignBtn.setTextColor(0xFFFFFFFF);
        alignBtn.setBackgroundResource(R.drawable.btn_secondary_bg);
        alignBtn.setText("Drag on Full Wallpaper to Align");
        alignBtn.setOnClickListener(v -> startActivity(new Intent(this, PositionPickerActivity.class)));
        LinearLayout.LayoutParams btnLp2 = new LinearLayout.LayoutParams(btnLp);
        btnLp2.topMargin = (int) (8 * getResources().getDisplayMetrics().density);
        container.addView(alignBtn, btnLp2);

        android.widget.ScrollView scroll = new android.widget.ScrollView(this);
        scroll.addView(container);
        LinearLayout sheet = new LinearLayout(this);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setBackgroundColor(0xff191a20);
        ImageView preview = new ImageView(this);
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        preview.setPadding(pad, pad / 2, pad, pad / 2);
        sheet.addView(preview, -1, pad * 7);
        sheet.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        glassPreview = preview;
        if (MediaState.wallpaperBitmap == null) MediaState.loadWallpaperFromProvider(this);
        applyGlassChange();
        AlertDialog dialog = new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Liquid Glass")
                .setView(sheet)
                .setPositiveButton("Done", null)
                .create();
        dialog.setOnDismissListener(d -> {
            glassPreview = null;
            preview.removeCallbacks(renderPreview);
            applyGlassChange();
        });
        dialog.show();
        dialog.getWindow().setLayout(-1, (int) (getResources().getDisplayMetrics().heightPixels * .86f));
    }

    private ImageView glassPreview;
    private final Runnable renderPreview = () -> {
        if (glassPreview == null) return;
        android.graphics.Bitmap source = MediaState.wallpaperBitmap;
        if (source == null) source = MediaState.rawArt;
        if (source == null) {
            source = android.graphics.Bitmap.createBitmap(480, 240, android.graphics.Bitmap.Config.ARGB_8888);
            android.graphics.drawable.GradientDrawable gradient = new android.graphics.drawable.GradientDrawable(
                    android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                    new int[]{0xff6432fa, 0xffe87394, 0xff123a83});
            gradient.setBounds(0, 0, 480, 240);
            gradient.draw(new android.graphics.Canvas(source));
        }
        android.graphics.Bitmap glass = ArtworkProcessor.createLiquidGlassCardBitmap(
                source, 480, 168, 42f, MediaState.accentColor, AppPrefs.getBlurRadius(this),
                AppPrefs.getGlassRefraction(this), AppPrefs.getGlassDispersion(this),
                AppPrefs.getGlassTint(this), AppPrefs.getGlassMaterial(this),
                AppPrefs.getWallpaperOffsetX(this), AppPrefs.getWallpaperOffsetY(this),
                null, 0, 0, this);
        glassPreview.setImageBitmap(glass);
    };

    private void opticalSlider(LinearLayout parent, String label, String key, int max, int initial) {
        addSlider(parent, label, max, AppPrefs.prefs(this).getInt(key, initial), "%", value -> {
            AppPrefs.prefs(this).edit().putInt(key, value).apply();
            applyGlassChange();
        });
    }

    private interface IntConsumer {
        void accept(int value);
    }

    private TextView makeLabel(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(0xFFFFFFFF);
        tv.setTextSize(13f);
        int top = (int) (10 * getResources().getDisplayMetrics().density);
        tv.setPadding(0, top, 0, 4);
        return tv;
    }

    private void addSlider(LinearLayout parent, String title, int max, int initial, String unit, IntConsumer onChange) {
        TextView label = makeLabel(title + ": " + initial + unit);
        SeekBar bar = new SeekBar(this);
        bar.setProgressTintList(android.content.res.ColorStateList.valueOf(0xff409cff));
        bar.setThumbTintList(android.content.res.ColorStateList.valueOf(0xffffffff));
        bar.setMax(max);
        bar.setProgress(initial);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                label.setText(title + ": " + progress + unit);
                onChange.accept(progress);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });
        parent.addView(label);
        parent.addView(bar);
    }

    private void applyGlassChange() {
        if (glassPreview != null) {
            glassPreview.removeCallbacks(renderPreview);
            glassPreview.postOnAnimation(renderPreview);
            return;
        }
        MediaState.forceRebuild(this);
        TunedMusicWidgetProvider.refreshAllWidgets(this);
        updateUI();
    }

    @Override
    protected void onResume() {
        super.onResume();
        currentActivity = new WeakReference<>(this);
        MediaNotificationListener.requestRefresh(this);
        TunedMusicWidgetProvider.refreshAllWidgets(this);
        updateUI();
    }

    @Override
    protected void onDestroy() {
        if (currentActivity.get() == this) {
            currentActivity.clear();
        }
        super.onDestroy();
    }

    private void updateUI() {
        MediaState.ensureBitmaps(this);
        int accent = MediaState.accentColor;
        String targetPkg = AppPrefs.getTargetPackage(this);
        String targetLabel = AppPrefs.getAppDisplayLabel(this, targetPkg);

        selectAppBtn.setText("Linked App: " + targetLabel);
        selectColorBtn.setText("Tint: " + AppPrefs.getAccentLabel(AppPrefs.getAccentMode(this)));
        selectBlurBtn.setText("Glass Optics: " + AppPrefs.getBlurRadius(this) + "px");
        int backdrop = AppPrefs.getBackdropMode(this);
        boolean hasWp = MediaState.wallpaperBitmap != null && !MediaState.wallpaperBitmap.isRecycled();
        if (backdrop == AppPrefs.BACKDROP_LIQUID_GLASS) {
            selectBackdropBtn.setText(hasWp
                    ? "Liquid Glass · Linked to Tuned WallpaperManager"
                    : "Liquid Glass · Pure iOS Frosted Mode");
        } else {
            selectBackdropBtn.setText("Backdrop: Album Art Blur (Tap for Liquid Glass)");
        }
        openAppBtn.setText(targetPkg.isEmpty() ? "Open YouTube Music" : "Open " + targetLabel);

        boolean granted = MediaNotificationListener.isPermissionGranted(this);
        if (granted) {
            String source = MediaState.activePackage != null
                    ? "Music linked · " + AppPrefs.getAppDisplayLabel(this, MediaState.activePackage)
                    : "iOS Liquid Glass ready · 16 widgets across 3 categories";
            statusText.setText(source);
            statusText.setTextColor(0xFFD6FFE0);
            grantPermissionBtn.setText("Notification Access Granted");
        } else {
            statusText.setText("iOS Liquid Glass ready · Time, Calendar & Music widgets");
            statusText.setTextColor(0xB8FFFFFF);
            grantPermissionBtn.setText("Grant Notification Access (for Music)");
        }

        // Music previews
        bindMusicPreview(previewVinylCompact, TunedMusicWidgetProvider.STYLE_VINYL_COMPACT, accent);
        bindMusicPreview(previewVinyl, AppPrefs.STYLE_VINYL_DISC, accent);
        bindMusicPreview(previewWide, AppPrefs.STYLE_WIDE_GLASS, accent);
        bindMusicPreview(previewPill, AppPrefs.STYLE_MINIMAL_PILL, accent);

        // Time previews
        bindTimePreviews(accent);

        // Calendar previews
        bindCalendarPreviews(accent);
    }

    private void bindMusicPreview(View root, int style, int accent) {
        ImageView bg = root.findViewById(R.id.tuned_blurred_bg);
        TextView title = root.findViewById(R.id.tuned_title);
        TextView artist = root.findViewById(R.id.tuned_artist);

        title.setText(MediaState.title);
        title.setTextColor((style == AppPrefs.STYLE_VINYL_DISC || style == TunedMusicWidgetProvider.STYLE_VINYL_COMPACT) ? accent : 0xFFFFFFFF);
        artist.setText(MediaState.artist);

        if (style == AppPrefs.STYLE_MINIMAL_PILL) {
            ImageButton playPause = root.findViewById(R.id.tuned_btn_play_pause);
            playPause.setImageResource(MediaState.isPlaying ? R.drawable.ic_pause : R.drawable.ic_play);
            bg.setImageBitmap(MediaState.blurredPillBgBitmap);
            ImageView disc = root.findViewById(R.id.tuned_disc_art);
            disc.setImageBitmap(MediaState.discBitmap);
        } else {
            bg.setImageBitmap(style == TunedMusicWidgetProvider.STYLE_VINYL_COMPACT
                    ? MediaState.blurredPillBgBitmap
                    : MediaState.blurredBgBitmap);
            TextView elapsed = root.findViewById(R.id.tuned_elapsed);
            TextView duration = root.findViewById(R.id.tuned_duration);
            ImageView progress = root.findViewById(R.id.tuned_progress_img);

            elapsed.setText(MediaState.formatTime(MediaState.getLivePositionMs()));
            elapsed.setTextColor(accent);
            duration.setText(MediaState.formatTime(MediaState.durationMs));
            duration.setTextColor(accent);
            progress.setImageBitmap(ArtworkProcessor.createProgressBarBitmap(
                    MediaState.getProgressFraction(), accent, AppPrefs.getMusicBarStyle(this)));

            if (style == AppPrefs.STYLE_WIDE_GLASS) {
                ImageButton playPause = root.findViewById(R.id.tuned_btn_play_pause);
                playPause.setImageResource(MediaState.isPlaying ? R.drawable.ic_pause : R.drawable.ic_play);
                ImageView square = root.findViewById(R.id.tuned_square_art);
                square.setImageBitmap(MediaState.squareArtBitmap);
            } else {
                ImageView disc = root.findViewById(R.id.tuned_disc_art);
                disc.setImageBitmap(MediaState.createSpinningVinylBitmap(this));
            }
        }
    }

    private void bindTimePreviews(int accent) {
        String zone = TunedGlassWidgets.getShortTimeZoneLabel();

        ImageView digitalBg = previewDigitalClock.findViewById(R.id.tuned_blurred_bg);
        digitalBg.setImageBitmap(MediaState.blurredBgBitmap);
        ((TextView) previewDigitalClock.findViewById(R.id.clock_time)).setTextColor(accent);
        ((TextView) previewDigitalClock.findViewById(R.id.clock_zone)).setText(zone);

        ImageView analogBg = previewAnalogClock.findViewById(R.id.tuned_blurred_bg);
        analogBg.setImageBitmap(MediaState.squareGlassBgBitmap);
        ((ImageView) previewAnalogClock.findViewById(R.id.analog_dial_face)).setImageBitmap(MediaState.analogDialBitmap);

        ImageView pillBg = previewTimePill.findViewById(R.id.tuned_blurred_bg);
        pillBg.setImageBitmap(MediaState.blurredPillBgBitmap);
        ((TextView) previewTimePill.findViewById(R.id.clock_time)).setTextColor(accent);
        ((TextView) previewTimePill.findViewById(R.id.clock_zone)).setText(zone);

        ((ImageView) previewGlassClockH.findViewById(R.id.clock_digits_img))
                .setImageBitmap(MediaState.glassClockHorizontalBitmap);
        ((ImageView) previewGlassClockV.findViewById(R.id.clock_digits_img))
                .setImageBitmap(MediaState.glassClockVerticalBitmap);
    }

    private void bindCalendarPreviews(int accent) {
        Calendar now = Calendar.getInstance();

        TunedGlassWidgets.bindPreview(findViewById(R.id.preview_year), TunedGlassWidgets.YEAR, now);
        TunedGlassWidgets.bindPreview(findViewById(R.id.preview_month_progress), TunedGlassWidgets.MONTH_PROGRESS, now);
        TunedGlassWidgets.bindPreview(findViewById(R.id.preview_world), TunedGlassWidgets.WORLD, now);
        ImageView todayBg = previewCalToday.findViewById(R.id.tuned_blurred_bg);
        todayBg.setImageBitmap(MediaState.squareGlassBgBitmap);
        ((TextView) previewCalToday.findViewById(R.id.cal_weekday)).setText(TunedGlassWidgets.getWeekdayFullUpper(now));
        TextView todayNum = previewCalToday.findViewById(R.id.cal_day_number);
        todayNum.setText(String.valueOf(now.get(Calendar.DAY_OF_MONTH)));
        todayNum.setTextColor(accent);
        ((TextView) previewCalToday.findViewById(R.id.cal_month_year)).setText(TunedGlassWidgets.getMonthYearLabel(now));
        ((TextView) previewCalToday.findViewById(R.id.cal_meta)).setText(TunedGlassWidgets.getWeekMetaLabel(now));

        ImageView monthBg = previewCalMonth.findViewById(R.id.tuned_blurred_bg);
        monthBg.setImageBitmap(MediaState.blurredBgBitmap);
        ((TextView) previewCalMonth.findViewById(R.id.cal_month_title)).setText(TunedGlassWidgets.getMonthUpper(now));
        TextView monthNum = previewCalMonth.findViewById(R.id.cal_day_number);
        monthNum.setText(String.valueOf(now.get(Calendar.DAY_OF_MONTH)));
        monthNum.setTextColor(accent);
        ((TextView) previewCalMonth.findViewById(R.id.cal_weekday)).setText(TunedGlassWidgets.getWeekdayFull(now));
        ((TextView) previewCalMonth.findViewById(R.id.cal_meta)).setText(TunedGlassWidgets.getYearAndWeekLabel(now));
        ((ImageView) previewCalMonth.findViewById(R.id.cal_month_grid_img)).setImageBitmap(MediaState.monthGridBitmap);

        ImageView weekBg = previewCalWeek.findViewById(R.id.tuned_blurred_bg);
        weekBg.setImageBitmap(MediaState.blurredPillBgBitmap);
        ((ImageView) previewCalWeek.findViewById(R.id.cal_week_strip_img)).setImageBitmap(MediaState.weekStripBitmap);

        ImageView sqBg = previewCalSquare.findViewById(R.id.tuned_blurred_bg);
        sqBg.setImageBitmap(MediaState.squareGlassBgBitmap);
        ((TextView) previewCalSquare.findViewById(R.id.cal_sq_month)).setText(TunedGlassWidgets.getMonthUpper(now));
        ((TextView) previewCalSquare.findViewById(R.id.cal_sq_year)).setText(String.valueOf(now.get(Calendar.YEAR)));
        ((ImageView) previewCalSquare.findViewById(R.id.cal_sq_grid_img)).setImageBitmap(MediaState.calendarSquareGridBitmap);
    }
}
