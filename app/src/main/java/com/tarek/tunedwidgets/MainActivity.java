package com.tarek.tunedwidgets;

import android.app.Activity;
import android.app.AlertDialog;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import java.lang.ref.WeakReference;
import java.util.List;

public class MainActivity extends Activity {

    private static WeakReference<MainActivity> currentActivity = new WeakReference<>(null);

    private TextView statusText;
    private Button selectAppBtn;
    private Button grantPermissionBtn;
    private Button openAppBtn;
    private ImageView previewBg;
    private ImageView previewDisc;
    private ImageView previewProgress;
    private TextView previewTitle;
    private TextView previewArtist;
    private TextView previewElapsed;
    private TextView previewDuration;
    private ImageButton previewPlayPause;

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
        grantPermissionBtn = findViewById(R.id.btn_grant_permission);
        Button pinWidgetBtn = findViewById(R.id.btn_pin_widget);
        openAppBtn = findViewById(R.id.btn_open_ytm);

        previewBg = findViewById(R.id.tuned_blurred_bg);
        previewDisc = findViewById(R.id.tuned_disc_art);
        previewProgress = findViewById(R.id.tuned_progress_img);
        previewTitle = findViewById(R.id.tuned_title);
        previewArtist = findViewById(R.id.tuned_artist);
        previewElapsed = findViewById(R.id.tuned_elapsed);
        previewDuration = findViewById(R.id.tuned_duration);
        previewPlayPause = findViewById(R.id.tuned_btn_play_pause);

        ImageButton previewPrev = findViewById(R.id.tuned_btn_prev);
        ImageButton previewNext = findViewById(R.id.tuned_btn_next);

        previewPrev.setOnClickListener(v -> MediaNotificationListener.skipToPrevious(this));
        previewNext.setOnClickListener(v -> MediaNotificationListener.skipToNext(this));
        previewPlayPause.setOnClickListener(v -> {
            MediaNotificationListener.togglePlayPause(this);
            MediaState.isPlaying = !MediaState.isPlaying;
            updateUI();
        });
        findViewById(R.id.tuned_info_container).setOnClickListener(v -> MediaNotificationListener.openTargetApp(this));

        selectAppBtn.setOnClickListener(v -> showTargetAppPicker());

        grantPermissionBtn.setOnClickListener(v -> {
            Intent intent = new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS);
            startActivity(intent);
        });

        pinWidgetBtn.setOnClickListener(v -> {
            AppWidgetManager manager = AppWidgetManager.getInstance(this);
            ComponentName provider = new ComponentName(this, TunedMusicWidgetProvider.class);
            if (manager != null && manager.isRequestPinAppWidgetSupported()) {
                manager.requestPinAppWidget(provider, null, null);
            } else {
                Toast.makeText(this, "Add 'Tuned Widgets' from your home screen widgets picker", Toast.LENGTH_LONG).show();
            }
        });

        openAppBtn.setOnClickListener(v -> MediaNotificationListener.openTargetApp(this));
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
        MediaState.ensureDefaultBitmaps();
        String targetPkg = AppPrefs.getTargetPackage(this);
        String targetLabel = AppPrefs.getAppDisplayLabel(this, targetPkg);
        selectAppBtn.setText("Linked App: " + targetLabel);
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
            statusText.setText("Grant Notification Access so the widget can read " + (targetPkg.isEmpty() ? "your music app" : targetLabel));
            statusText.setTextColor(0xFFFFB4C8);
            grantPermissionBtn.setText("Grant Notification Access");
        }

        int accent = MediaState.accentColor;
        previewBg.setImageBitmap(MediaState.blurredBgBitmap);
        previewDisc.setImageBitmap(MediaState.discBitmap);
        previewProgress.setImageBitmap(ArtworkProcessor.createProgressBarBitmap(MediaState.getProgressFraction(), accent));

        previewTitle.setText(MediaState.title);
        previewTitle.setTextColor(accent);
        previewArtist.setText(MediaState.artist);

        previewElapsed.setText(MediaState.formatTime(MediaState.getLivePositionMs()));
        previewElapsed.setTextColor(accent);
        previewDuration.setText(MediaState.formatTime(MediaState.durationMs));
        previewDuration.setTextColor(accent);

        previewPlayPause.setImageResource(MediaState.isPlaying ? R.drawable.ic_pause : R.drawable.ic_play);
    }
}
