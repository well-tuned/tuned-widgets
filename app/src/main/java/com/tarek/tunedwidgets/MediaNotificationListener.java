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
import android.os.Looper;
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
    private MediaSessionManager sessionManager;

    private final MediaSessionManager.OnActiveSessionsChangedListener sessionsListener =
            this::pickBestController;

    private final MediaController.Callback controllerCallback = new MediaController.Callback() {
        @Override
        public void onMetadataChanged(MediaMetadata metadata) {
            applyMetadata(metadata);
            TunedMusicWidgetProvider.refreshMusicWidgets(MediaNotificationListener.this);
            MainActivity.notifyStateChanged();
        }

        @Override
        public void onPlaybackStateChanged(PlaybackState state) {
            applyPlaybackState(state);
            wakeAnimation();
            TunedMusicWidgetProvider.refreshMusicWidgets(MediaNotificationListener.this);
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

    private static final long FRAME_INTERVAL_MS = 50L; // 20 fps; RemoteViews host may throttle.
    private final Runnable tickRunnable = new Runnable() {
        @Override
        public void run() {
            long frameStart = SystemClock.uptimeMillis();
            android.os.PowerManager power = (android.os.PowerManager) getSystemService(Context.POWER_SERVICE);
            boolean interactive = power == null || power.isInteractive();
            boolean animated = false;
            if (interactive && MediaState.isPlaying) {
                animated = TunedMusicWidgetProvider.refreshPlaybackFrame(MediaNotificationListener.this);
                animated |= MainActivity.notifyMusicFrame();
            }
            // A frame is generated from elapsed time, not a fixed angle increment. Frames can
            // be skipped under load without jumping backwards or slowing the record down.
            long delay = animated ? Math.max(8L, FRAME_INTERVAL_MS - (SystemClock.uptimeMillis() - frameStart))
                    : 1000L;
            mainHandler.postDelayed(this, delay);
        }
    };

    private void wakeAnimation() {
        mainHandler.removeCallbacks(tickRunnable);
        mainHandler.post(tickRunnable);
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
        mainHandler.removeCallbacks(tickRunnable);
        mainHandler.post(tickRunnable);
    }

    @Override
    public void onListenerDisconnected() {
        super.onListenerDisconnected();
        mainHandler.removeCallbacks(tickRunnable);
        if (sessionManager != null) {
            sessionManager.removeOnActiveSessionsChangedListener(sessionsListener);
        }
        detachController();
        MediaState.positionMs = MediaState.getLivePositionMs();
        MediaState.lastUpdateElapsedMs = SystemClock.elapsedRealtime();
        MediaState.setPlaying(false);
        instance = null;
    }

    @Override
    public void onDestroy() {
        mainHandler.removeCallbacks(tickRunnable);
        if (sessionManager != null) {
            sessionManager.removeOnActiveSessionsChangedListener(sessionsListener);
        }
        detachController();
        MediaState.positionMs = MediaState.getLivePositionMs();
        MediaState.lastUpdateElapsedMs = SystemClock.elapsedRealtime();
        MediaState.setPlaying(false);
        instance = null;
        super.onDestroy();
    }

    private void pickBestController(List<MediaController> controllers) {
        if (controllers == null || controllers.isEmpty()) {
            detachController();
            MediaState.positionMs = MediaState.getLivePositionMs();
            MediaState.setPlaying(false);
            TunedMusicWidgetProvider.refreshMusicWidgets(this);
            MainActivity.notifyStateChanged();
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
                MediaState.positionMs = MediaState.getLivePositionMs();
                MediaState.setPlaying(false);
                MediaState.activePackage = targetPkg;
                TunedMusicWidgetProvider.refreshMusicWidgets(this);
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
            TunedMusicWidgetProvider.refreshMusicWidgets(this);
            MainActivity.notifyStateChanged();
            return;
        }

        detachController();
        activeController = chosen;
        MediaState.activePackage = chosen.getPackageName();
        activeController.registerCallback(controllerCallback, mainHandler);
        applyMetadata(chosen.getMetadata());
        applyPlaybackState(chosen.getPlaybackState());
        TunedMusicWidgetProvider.refreshMusicWidgets(this);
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
        MediaState.durationMs = Math.max(0L, duration);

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
            MediaState.positionMs = MediaState.getLivePositionMs();
            MediaState.lastUpdateElapsedMs = SystemClock.elapsedRealtime();
            MediaState.setPlaying(false);
            return;
        }
        long now = SystemClock.elapsedRealtime();
        long anchor = state.getLastPositionUpdateTime();
        long position = state.getPosition() >= 0L ? state.getPosition() : MediaState.getLivePositionMs();
        boolean playing = state.getState() == PlaybackState.STATE_PLAYING;
        float speed = state.getPlaybackSpeed();
        // PlaybackState position refers to the controller's own elapsed-realtime timestamp.
        // Preserve it to eliminate recurring progress jumps on callbacks.
        if (playing && state.getPosition() >= 0L && anchor > 0L && anchor <= now) {
            position += (long) ((now - anchor) * speed);
        }
        MediaState.positionMs = Math.max(0L, position);
        MediaState.lastUpdateElapsedMs = now;
        MediaState.playbackSpeed = speed;
        MediaState.setPlaying(playing);
    }
}
