package com.mohammedpalash.deenverse;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.MediaPlayer;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;

/** Background tilawat playback: foreground service + media session so audio
 *  keeps playing after leaving the app, with notification play/pause/stop. */
public class AudioService extends Service {
    public static final String ACTION_PLAY = "com.mohammedpalash.deenverse.AUDIO_PLAY";
    public static final String ACTION_PAUSE = "com.mohammedpalash.deenverse.AUDIO_PAUSE";
    public static final String ACTION_RESUME = "com.mohammedpalash.deenverse.AUDIO_RESUME";
    public static final String ACTION_STOP = "com.mohammedpalash.deenverse.AUDIO_STOP";
    public static final String ACTION_NEXT = "com.mohammedpalash.deenverse.AUDIO_NEXT";
    public static final String ACTION_PREV = "com.mohammedpalash.deenverse.AUDIO_PREV";
    private static final String CHANNEL = "deenverse_audio";
    private static final int NOTIF_ID = 4101;

    public interface Listener { void onEvent(String event); }
    public static Listener listener;

    private MediaPlayer player;
    private MediaSession session;
    private AudioManager audioManager;
    private AudioFocusRequest focusRequest;
    private String title = "তিলাওয়াত";
    private String subtitle = "মিশারি রাশিদ আল-আফাসি";
    private boolean playing = false;

    @Override
    public void onCreate() {
        super.onCreate();
        audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        session = new MediaSession(this, "DeenverseAudio");
        session.setCallback(new MediaSession.Callback() {
            @Override public void onPlay() { resume(); }
            @Override public void onPause() { pause(); }
            @Override public void onStop() { stopAll(); }
            @Override public void onSkipToNext() { emit("next"); }
            @Override public void onSkipToPrevious() { emit("prev"); }
        });
        session.setActive(true);
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null && nm.getNotificationChannel(CHANNEL) == null) {
                NotificationChannel ch = new NotificationChannel(
                        CHANNEL, "তিলাওয়াত", NotificationManager.IMPORTANCE_LOW);
                ch.setDescription("Deenverse তিলাওয়াত চলার সময়ের নোটিফিকেশন");
                ch.setShowBadge(false);
                nm.createNotificationChannel(ch);
            }
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent != null ? intent.getAction() : null;
        if (ACTION_PLAY.equals(action)) {
            String url = intent.getStringExtra("url");
            title = intent.getStringExtra("title") != null ? intent.getStringExtra("title") : title;
            subtitle = intent.getStringExtra("subtitle") != null
                    ? intent.getStringExtra("subtitle") : subtitle;
            playUrl(url);
        } else if (ACTION_PAUSE.equals(action)) {
            pause();
        } else if (ACTION_RESUME.equals(action)) {
            resume();
        } else if (ACTION_NEXT.equals(action)) {
            emit("next");
        } else if (ACTION_PREV.equals(action)) {
            emit("prev");
        } else if (ACTION_STOP.equals(action)) {
            stopAll();
            emit("stopped");
        }
        return START_STICKY;
    }

    private void emit(String event) {
        if (listener != null) listener.onEvent(event);
    }

    private void requestFocus() {
        if (audioManager == null) return;
        AudioAttributes attrs = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build();
        if (Build.VERSION.SDK_INT >= 26) {
            focusRequest = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(attrs)
                    .setOnAudioFocusChangeListener(new AudioManager.OnAudioFocusChangeListener() {
                        @Override public void onAudioFocusChange(int change) {
                            if (change == AudioManager.AUDIOFOCUS_LOSS
                                    || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
                                pause();
                            }
                        }
                    })
                    .build();
            audioManager.requestAudioFocus(focusRequest);
        } else {
            audioManager.requestAudioFocus(null, AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN);
        }
    }

    private void playUrl(String url) {
        if (url == null || url.isEmpty()) return;
        requestFocus();
        releasePlayer();
        player = new MediaPlayer();
        player.setWakeMode(getApplicationContext(), PowerManager.PARTIAL_WAKE_LOCK);
        player.setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build());
        player.setOnPreparedListener(new MediaPlayer.OnPreparedListener() {
            @Override public void onPrepared(MediaPlayer mp) {
                mp.start();
                playing = true;
                updateSession();
                startForegroundCompat();
                emit("play");
            }
        });
        player.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
            @Override public void onCompletion(MediaPlayer mp) {
                playing = false;
                updateSession();
                emit("ended");
            }
        });
        player.setOnErrorListener(new MediaPlayer.OnErrorListener() {
            @Override public boolean onError(MediaPlayer mp, int what, int extra) {
                playing = false;
                updateSession();
                emit("error");
                return true;
            }
        });
        try {
            player.setDataSource(url);
            playing = true;
            updateSession();
            startForegroundCompat();
            player.prepareAsync();
        } catch (Exception e) {
            playing = false;
            emit("error");
        }
    }

    private void pause() {
        if (player != null && playing) {
            try { player.pause(); } catch (Exception ignored) {}
        }
        playing = false;
        updateSession();
        startForegroundCompat();
        emit("pause");
    }

    private void resume() {
        if (player == null) return;
        requestFocus();
        try { player.start(); } catch (Exception ignored) {}
        playing = true;
        updateSession();
        startForegroundCompat();
        emit("play");
    }

    private void stopAll() {
        playing = false;
        releasePlayer();
        updateSession();
        stopForeground(true);
        stopSelf();
    }

    private void releasePlayer() {
        if (player != null) {
            try { player.stop(); } catch (Exception ignored) {}
            player.release();
            player = null;
        }
    }

    private void updateSession() {
        if (session == null) return;
        session.setMetadata(new MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, title)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, subtitle)
                .putString(MediaMetadata.METADATA_KEY_ALBUM, "Deenverse")
                .build());
        long actions = PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE
                | PlaybackState.ACTION_STOP | PlaybackState.ACTION_SKIP_TO_NEXT
                | PlaybackState.ACTION_SKIP_TO_PREVIOUS;
        session.setPlaybackState(new PlaybackState.Builder()
                .setActions(actions)
                .setState(playing ? PlaybackState.STATE_PLAYING : PlaybackState.STATE_PAUSED,
                        PlaybackState.PLAYBACK_POSITION_UNKNOWN, playing ? 1f : 0f)
                .build());
    }

    private PendingIntent actionIntent(String action, int code) {
        Intent i = new Intent(this, AudioService.class).setAction(action);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getService(this, code, i, flags);
    }

    private void startForegroundCompat() {
        Intent open = new Intent(this, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent content = PendingIntent.getActivity(this, 4100, open, flags);

        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL)
                : new Notification.Builder(this);
        b.setSmallIcon(getResources().getIdentifier("ic_launcher", "mipmap", getPackageName()))
                .setContentTitle(title)
                .setContentText(subtitle)
                .setContentIntent(content)
                .setOngoing(playing)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setOnlyAlertOnce(true)
                .addAction(new Notification.Action.Builder(
                        android.R.drawable.ic_media_previous, "আগের আয়াত",
                        actionIntent(ACTION_PREV, 4102)).build())
                .addAction(new Notification.Action.Builder(
                        playing ? android.R.drawable.ic_media_pause
                                : android.R.drawable.ic_media_play,
                        playing ? "থামান" : "চালু করুন",
                        actionIntent(playing ? ACTION_PAUSE : ACTION_RESUME, 4103)).build())
                .addAction(new Notification.Action.Builder(
                        android.R.drawable.ic_media_next, "পরের আয়াত",
                        actionIntent(ACTION_NEXT, 4104)).build())
                .addAction(new Notification.Action.Builder(
                        android.R.drawable.ic_menu_close_clear_cancel, "বন্ধ করুন",
                        actionIntent(ACTION_STOP, 4105)).build())
                .setStyle(new Notification.MediaStyle()
                        .setMediaSession(session.getSessionToken())
                        .setShowActionsInCompactView(0, 1, 2));
        Notification n = b.build();
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
        } else {
            startForeground(NOTIF_ID, n);
        }
    }

    @Override
    public void onDestroy() {
        releasePlayer();
        if (session != null) {
            session.setActive(false);
            session.release();
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }
}
