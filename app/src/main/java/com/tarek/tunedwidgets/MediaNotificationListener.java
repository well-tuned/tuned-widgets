package com.tarek.tunedwidgets;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.provider.Settings;
import android.service.notification.NotificationListenerService;
import android.view.KeyEvent;

import java.util.List;

public class MediaNotificationListener extends NotificationListenerService {

    private static final String[] PREFERRED_PACKAGES = new String[]{
            "app.morphe.android.apps.youtube.music",
            "app.revanced.android.apps.youtube.music",
            "com.google.android.apps.youtube.music",
            "vanced.android.apps.youtube.music"
    };

    private static volatile MediaController activeController = null;
    private static volatile MediaNotificationListener instance = null;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private HandlerThread spinThread;
    private Handler spinHandler;
    private PowerManager powerManager;
    private int spinTickCount = 0;
    private MediaSessionManager sessionManager;

    private final MediaSessionManager.OnActiveSessionsChangedListener sessionsListener =
            this::pickBestController;

    private final MediaController.Callback controllerCallback = new MediaController.Callback() {
        @Override
        public void onMetadataChanged(MediaMetadata metadata) {
            applyMetadata(metadata);
            TunedMusicWidgetProvider.refreshAllWidgets(MediaNotificationListener.this);
            MainActivity.notifyStateChanged();
        }

        @Override
        public void onPlaybackStateChanged(PlaybackState state) {
            applyPlaybackState(state);
            TunedMusicWidgetProvider.refreshAllWidgets(MediaNotificationListener.this);
            MainActivity.notifyStateChanged();
        }

        @Override
        public void onSessionDestroyed() {
            if (sessionManager != null) {
                try {
                    pickBestController(sessionManager.getActiveSessions(
                            new ComponentName(MediaNotificationListener.this, MediaNotificationListener.class)
                    ));
                } catch (SecurityException ignored) {
                }
            }
        }
    };

    private final Runnable tickRunnable = new Runnable() {
        @Override
        public void run() {
            Handler h = spinHandler;
            if (h == null) {
                return;
            }
            boolean screenOn = powerManager == null || powerManager.isInteractive();
            if (screenOn && MediaState.isPlaying) {
                spinTickCount++;
                MediaState.vinylAngle = (MediaState.vinylAngle + 1f) % 360f;
                if (TunedMusicWidgetProvider.hasActiveVinylWidgets(MediaNotificationListener.this)) {
                    boolean squiggly = AppPrefs.getMusicBarStyle(MediaNotificationListener.this) == AppPrefs.BAR_STYLE_SQUIGGLY;
                    boolean updateBar = squiggly ? (spinTickCount % 2 == 0) : (spinTickCount % 8 == 0);
                    boolean updateTime = (spinTickCount % 15 == 0);
                    TunedMusicWidgetProvider.refreshVinylSpinOnly(
                            MediaNotificationListener.this, updateBar, updateTime);
                }
                if (spinTickCount % 4 == 0) {
                    MainActivity.notifyStateChanged();
                }
                // ~15 FPS (66ms) on a dedicated background thread using pre-baked double-buffered layers
                h.postDelayed(this, 66L);
            } else {
                h.postDelayed(this, screenOn ? 500L : 1500L);
            }
        }
    };

    private void startSpinLoop() {
        if (spinThread == null) {
            spinThread = new HandlerThread("vinyl-spin");
            spinThread.start();
            spinHandler = new Handler(spinThread.getLooper());
        }
        powerManager = (PowerManager) getSystemService(Context.POWER_SERVICE);
        spinHandler.removeCallbacks(tickRunnable);
        spinHandler.post(tickRunnable);
    }

    private void stopSpinLoop() {
        if (spinHandler != null) {
            spinHandler.removeCallbacks(tickRunnable);
            spinHandler = null;
        }
        if (spinThread != null) {
            spinThread.quitSafely();
            spinThread = null;
        }
    }

    public static boolean isPermissionGranted(Context context) {
        String flat = Settings.Secure.getString(context.getContentResolver(), "enabled_notification_listeners");
        if (flat == null || flat.isEmpty()) {
            return false;
        }
        String pkg = context.getPackageName();
        return flat.contains(pkg);
    }

    public static void requestRefresh(Context context) {
        if (instance != null && instance.sessionManager != null) {
            try {
                instance.pickBestController(instance.sessionManager.getActiveSessions(
                        new ComponentName(context, MediaNotificationListener.class)
                ));
            } catch (SecurityException ignored) {
            }
        }
    }

    public static void togglePlayPause(Context context) {
        MediaController controller = activeController;
        if (controller != null) {
            PlaybackState state = controller.getPlaybackState();
            if (state != null && state.getState() == PlaybackState.STATE_PLAYING) {
                controller.getTransportControls().pause();
            } else {
                controller.getTransportControls().play();
            }
            return;
        }
        dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE);
    }

    public static void skipToNext(Context context) {
        MediaController controller = activeController;
        if (controller != null) {
            controller.getTransportControls().skipToNext();
            return;
        }
        dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_NEXT);
    }

    public static void skipToPrevious(Context context) {
        MediaController controller = activeController;
        if (controller != null) {
            controller.getTransportControls().skipToPrevious();
            return;
        }
        dispatchMediaKey(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS);
    }

    public static void openTargetApp(Context context) {
        // 1. Always respect explicit user choice first.
        String chosen = AppPrefs.getTargetPackage(context);
        if (!chosen.isEmpty()) {
            Intent chosenIntent = context.getPackageManager().getLaunchIntentForPackage(chosen);
            if (chosenIntent != null) {
                chosenIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(chosenIntent);
                return;
            }
        }
        // 2. Otherwise open active player if known.
        String pkg = MediaState.activePackage;
        if (pkg != null) {
            Intent activeIntent = context.getPackageManager().getLaunchIntentForPackage(pkg);
            if (activeIntent != null) {
                activeIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(activeIntent);
                return;
            }
        }
        // 3. Otherwise try known YouTube Music packages (Morphe first).
        for (String candidate : PREFERRED_PACKAGES) {
            Intent intent = context.getPackageManager().getLaunchIntentForPackage(candidate);
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(intent);
                return;
            }
        }
        // 4. Fallback to opening Tuned Widgets itself.
        Intent self = new Intent(context, MainActivity.class);
        self.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(self);
    }

    private static void dispatchMediaKey(Context context, int keyCode) {
        AudioManager audioManager = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        if (audioManager == null) {
            return;
        }
        long now = SystemClock.uptimeMillis();
        audioManager.dispatchMediaKeyEvent(new KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0));
        audioManager.dispatchMediaKeyEvent(new KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0));
    }

    @Override
    public void onListenerConnected() {
        super.onListenerConnected();
        instance = this;
        sessionManager = (MediaSessionManager) getSystemService(Context.MEDIA_SESSION_SERVICE);
        if (sessionManager != null) {
            ComponentName component = new ComponentName(this, MediaNotificationListener.class);
            try {
                sessionManager.addOnActiveSessionsChangedListener(sessionsListener, component, mainHandler);
                pickBestController(sessionManager.getActiveSessions(component));
            } catch (SecurityException ignored) {
            }
        }
        startSpinLoop();
    }

    @Override
    public void onListenerDisconnected() {
        super.onListenerDisconnected();
        stopSpinLoop();
        if (sessionManager != null) {
            sessionManager.removeOnActiveSessionsChangedListener(sessionsListener);
        }
        detachController();
        instance = null;
    }

    @Override
    public void onDestroy() {
        stopSpinLoop();
        if (sessionManager != null) {
            sessionManager.removeOnActiveSessionsChangedListener(sessionsListener);
        }
        detachController();
        instance = null;
        super.onDestroy();
    }

    private void pickBestController(List<MediaController> controllers) {
        if (controllers == null || controllers.isEmpty()) {
            return;
        }

        MediaController chosen = null;
        String targetPkg = AppPrefs.getTargetPackage(this);

        // If the user explicitly picked a target app, strictly prefer it.
        if (!targetPkg.isEmpty()) {
            for (MediaController c : controllers) {
                if (targetPkg.equals(c.getPackageName())) {
                    chosen = c;
                    break;
                }
            }
            if (chosen == null) {
                // Selected app currently has no active media session; keep widget idle/bound to it.
                detachController();
                MediaState.activePackage = targetPkg;
                TunedMusicWidgetProvider.refreshAllWidgets(this);
                MainActivity.notifyStateChanged();
                return;
            }
        }

        // Auto mode: prefer playing YouTube Music variant (Morphe -> ReVanced -> Official).
        if (chosen == null) {
            for (MediaController c : controllers) {
                if (isYouTubeMusicPackage(c.getPackageName()) && isControllerPlaying(c)) {
                    chosen = c;
                    break;
                }
            }
        }
        // Second priority: any YouTube Music variant.
        if (chosen == null) {
            for (MediaController c : controllers) {
                if (isYouTubeMusicPackage(c.getPackageName())) {
                    chosen = c;
                    break;
                }
            }
        }
        // Third priority: any currently playing media app.
        if (chosen == null) {
            for (MediaController c : controllers) {
                if (isControllerPlaying(c)) {
                    chosen = c;
                    break;
                }
            }
        }
        // Fallback: first active session.
        if (chosen == null) {
            chosen = controllers.get(0);
        }

        if (activeController != null && activeController.getSessionToken().equals(chosen.getSessionToken())) {
            applyMetadata(chosen.getMetadata());
            applyPlaybackState(chosen.getPlaybackState());
            TunedMusicWidgetProvider.refreshAllWidgets(this);
            MainActivity.notifyStateChanged();
            return;
        }

        detachController();
        activeController = chosen;
        MediaState.activePackage = chosen.getPackageName();
        activeController.registerCallback(controllerCallback, mainHandler);
        applyMetadata(chosen.getMetadata());
        applyPlaybackState(chosen.getPlaybackState());
        TunedMusicWidgetProvider.refreshAllWidgets(this);
        MainActivity.notifyStateChanged();
    }

    private void detachController() {
        if (activeController != null) {
            try {
                activeController.unregisterCallback(controllerCallback);
            } catch (Exception ignored) {
            }
            activeController = null;
        }
    }

    private boolean isYouTubeMusicPackage(String pkg) {
        if (pkg == null) {
            return false;
        }
        for (String preferred : PREFERRED_PACKAGES) {
            if (preferred.equals(pkg)) {
                return true;
            }
        }
        return pkg.contains("youtube.music");
    }

    private boolean isControllerPlaying(MediaController controller) {
        PlaybackState state = controller.getPlaybackState();
        return state != null && state.getState() == PlaybackState.STATE_PLAYING;
    }

    private void applyMetadata(MediaMetadata metadata) {
        if (metadata == null) {
            return;
        }
        String title = metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE);
        if (title == null || title.isEmpty()) {
            title = metadata.getString(MediaMetadata.METADATA_KEY_TITLE);
        }
        if (title != null && !title.isEmpty()) {
            MediaState.title = title;
        }

        String artist = metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE);
        if (artist == null || artist.isEmpty()) {
            artist = metadata.getString(MediaMetadata.METADATA_KEY_ARTIST);
        }
        if (artist != null && !artist.isEmpty()) {
            MediaState.artist = artist;
        }

        long duration = metadata.getLong(MediaMetadata.METADATA_KEY_DURATION);
        if (duration > 0L) {
            MediaState.durationMs = duration;
        }

        Bitmap art = metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
        if (art == null) {
            art = metadata.getBitmap(MediaMetadata.METADATA_KEY_ART);
        }
        if (art == null) {
            art = metadata.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON);
        }
        if (art != null) {
            MediaState.updateArtwork(this, art);
        }
    }

    private void applyPlaybackState(PlaybackState state) {
        if (state == null) {
            return;
        }
        MediaState.isPlaying = state.getState() == PlaybackState.STATE_PLAYING;
        if (state.getPosition() >= 0L) {
            MediaState.positionMs = state.getPosition();
            MediaState.lastUpdateElapsedMs = SystemClock.elapsedRealtime();
        }
    }
}
