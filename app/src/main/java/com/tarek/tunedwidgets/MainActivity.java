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

    private View previewVinyl;
    private View previewWide;
    private View previewPill;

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

        previewVinyl = findViewById(R.id.preview_vinyl);
        previewWide = findViewById(R.id.preview_wide);
        previewPill = findViewById(R.id.preview_pill);

        findViewById(R.id.btn_add_vinyl).setOnClickListener(v -> pinWidget(VinylDiscWidgetProvider.class, "Vinyl Disc"));
        findViewById(R.id.btn_add_wide).setOnClickListener(v -> pinWidget(WideGlassWidgetProvider.class, "Wide Glass Bar"));
        findViewById(R.id.btn_add_pill).setOnClickListener(v -> pinWidget(MinimalPillWidgetProvider.class, "Minimal Pill"));

        selectAppBtn.setOnClickListener(v -> showTargetAppPicker());
        selectColorBtn.setOnClickListener(v -> showColorPicker());
        selectBlurBtn.setOnClickListener(v -> showBlurPicker());
        selectBackdropBtn.setOnClickListener(v -> toggleBackdropMode());

        grantPermissionBtn.setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        );

        openAppBtn.setOnClickListener(v -> MediaNotificationListener.openTargetApp(this));
        findViewById(R.id.btn_check_update).setOnClickListener(v -> AppUpdater.checkForUpdates(this));
    }

    private void pinWidget(Class<?> providerClass, String label) {
        AppWidgetManager manager = AppWidgetManager.getInstance(this);
        ComponentName provider = new ComponentName(this, providerClass);
        if (manager != null && manager.isRequestPinAppWidgetSupported()) {
            manager.requestPinAppWidget(provider, null, null);
        } else {
            Toast.makeText(this, "Add 'Music — " + label + "' from your home screen widgets picker", Toast.LENGTH_LONG).show();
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
                .setTitle("Accent Color")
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
                Toast.makeText(this, "Open Tuned WallpaperManager & pick a folder first", Toast.LENGTH_LONG).show();
                Intent launch = getPackageManager().getLaunchIntentForPackage("com.tarek.tunedwallpaper");
                if (launch != null) {
                    startActivity(launch);
                }
                return;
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

        TextView materialLabel = makeLabel("Material: " + (AppPrefs.getGlassMaterial(this) == AppPrefs.MATERIAL_CLEAR ? "Clear" : "Regular"));
        Button materialBtn = new Button(this);
        materialBtn.setAllCaps(false);
        materialBtn.setText(AppPrefs.getGlassMaterial(this) == AppPrefs.MATERIAL_CLEAR
                ? "Switch to Regular (Frosted)"
                : "Switch to Clear (Transparent)");
        materialBtn.setOnClickListener(v -> {
            int next = AppPrefs.getGlassMaterial(this) == AppPrefs.MATERIAL_CLEAR
                    ? AppPrefs.MATERIAL_REGULAR
                    : AppPrefs.MATERIAL_CLEAR;
            AppPrefs.setGlassMaterial(this, next);
            materialLabel.setText("Material: " + (next == AppPrefs.MATERIAL_CLEAR ? "Clear" : "Regular"));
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
        addSlider(container, "SDF Refraction", 100, AppPrefs.getGlassRefraction(this), "%", val -> {
            AppPrefs.setGlassRefraction(this, val);
            applyGlassChange();
        });
        addSlider(container, "Chromatic Dispersion", 100, AppPrefs.getGlassDispersion(this), "%", val -> {
            AppPrefs.setGlassDispersion(this, val);
            applyGlassChange();
        });
        addSlider(container, "Glass Tint", 100, AppPrefs.getGlassTint(this), "%", val -> {
            AppPrefs.setGlassTint(this, val);
            applyGlassChange();
        });
        addSlider(container, "Wallpaper Y Position (Top → Bottom)", 100, AppPrefs.getWallpaperOffsetY(this), "%", val -> {
            AppPrefs.setWallpaperOffsetY(this, val);
            applyGlassChange();
        });

        Button autoAlignBtn = new Button(this);
        autoAlignBtn.setAllCaps(false);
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
        container.addView(autoAlignBtn);

        Button alignBtn = new Button(this);
        alignBtn.setAllCaps(false);
        alignBtn.setText("Drag on Full Wallpaper to Align");
        alignBtn.setOnClickListener(v -> startActivity(new Intent(this, PositionPickerActivity.class)));
        container.addView(alignBtn);

        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Liquid Glass & Blur Settings")
                .setView(container)
                .setPositiveButton("Done", null)
                .show();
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
        bar.setMax(max);
        bar.setProgress(initial);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                label.setText(title + ": " + progress + unit);
                if (fromUser) {
                    onChange.accept(progress);
                }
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
        selectColorBtn.setText("Color: " + AppPrefs.getAccentLabel(AppPrefs.getAccentMode(this)));
        selectBlurBtn.setText("Glass / Blur: " + AppPrefs.getBlurRadius(this) + "px");
        int backdrop = AppPrefs.getBackdropMode(this);
        selectBackdropBtn.setText(backdrop == AppPrefs.BACKDROP_LIQUID_GLASS
                ? "Backdrop: Liquid Glass (Tuned WallpaperManager)"
                : "Backdrop: Album Art Blur (Tap for Liquid Glass)");
        openAppBtn.setText(targetPkg.isEmpty() ? "Open YouTube Music" : "Open " + targetLabel);

        boolean granted = MediaNotificationListener.isPermissionGranted(this);
        if (granted) {
            String source = MediaState.activePackage != null
                    ? "Connected: " + AppPrefs.getAppDisplayLabel(this, MediaState.activePackage)
                    : "Ready — play music in " + (targetPkg.isEmpty() ? "your player" : targetLabel);
            statusText.setText(source);
            statusText.setTextColor(0xFF4ADE80);
            grantPermissionBtn.setText("Notification Access Granted");
        } else {
            statusText.setText("Tap 'Grant Notification Access' to link " + (targetPkg.isEmpty() ? "your music app" : targetLabel));
            statusText.setTextColor(0xFFFFB4C8);
            grantPermissionBtn.setText("Grant Notification Access");
        }

        bindPreview(previewVinyl, AppPrefs.STYLE_VINYL_DISC, accent);
        bindPreview(previewWide, AppPrefs.STYLE_WIDE_GLASS, accent);
        bindPreview(previewPill, AppPrefs.STYLE_MINIMAL_PILL, accent);
    }

    private void bindPreview(View root, int style, int accent) {
        ImageView bg = root.findViewById(R.id.tuned_blurred_bg);
        TextView title = root.findViewById(R.id.tuned_title);
        TextView artist = root.findViewById(R.id.tuned_artist);

        title.setText(MediaState.title);
        title.setTextColor(style == AppPrefs.STYLE_VINYL_DISC ? accent : 0xFFFFFFFF);
        artist.setText(MediaState.artist);

        if (style == AppPrefs.STYLE_MINIMAL_PILL) {
            ImageButton playPause = root.findViewById(R.id.tuned_btn_play_pause);
            playPause.setImageResource(MediaState.isPlaying ? R.drawable.ic_pause : R.drawable.ic_play);
            bg.setImageBitmap(MediaState.blurredPillBgBitmap);
            ImageView disc = root.findViewById(R.id.tuned_disc_art);
            disc.setImageBitmap(MediaState.discBitmap);
        } else {
            bg.setImageBitmap(MediaState.blurredBgBitmap);
            TextView elapsed = root.findViewById(R.id.tuned_elapsed);
            TextView duration = root.findViewById(R.id.tuned_duration);
            ImageView progress = root.findViewById(R.id.tuned_progress_img);

            elapsed.setText(MediaState.formatTime(MediaState.getLivePositionMs()));
            elapsed.setTextColor(accent);
            duration.setText(MediaState.formatTime(MediaState.durationMs));
            duration.setTextColor(accent);
            progress.setImageBitmap(ArtworkProcessor.createProgressBarBitmap(MediaState.getProgressFraction(), accent));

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
}
