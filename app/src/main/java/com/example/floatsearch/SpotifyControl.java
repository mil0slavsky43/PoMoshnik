package com.example.floatsearch;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.media.AudioManager;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import android.widget.Toast;

/** Управляет Spotify в фоне, не открывая его окно. */
class SpotifyControl {
    private static final String PACKAGE = "com.spotify.music";

    private final Context context;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private String startedPlaylist = "";

    SpotifyControl(Context context) {
        this.context = context;
    }

    void toggle() {
        MediaController controller = find();
        if (controller == null) {
            sendKey(KeyEvent.KEYCODE_MEDIA_PLAY);
            handler.postDelayed(() -> {
                AudioManager audio = context.getSystemService(AudioManager.class);
                if (!audio.isMusicActive()) {
                    message("Spotify не ответил. Откройте его один раз и проверьте разрешение в приложении");
                }
            }, 3000);
            return;
        }
        if (isPlaying(controller)) {
            controller.getTransportControls().pause();
            return;
        }
        String playlist = playlistUri();
        if (playlist.isEmpty() || playlist.equals(startedPlaylist)) {
            controller.getTransportControls().play();
            return;
        }
        controller.getTransportControls().playFromUri(Uri.parse(playlist), null);
        startedPlaylist = playlist;
        // если запуск по ссылке не поддержан, продолжаем то, что играло последним
        handler.postDelayed(() -> {
            MediaController current = find();
            if (current != null && !isPlaying(current)) current.getTransportControls().play();
        }, 2000);
    }

    void next() {
        MediaController controller = find();
        if (controller != null) controller.getTransportControls().skipToNext();
        else sendKey(KeyEvent.KEYCODE_MEDIA_NEXT);
    }

    private boolean isPlaying(MediaController controller) {
        PlaybackState state = controller.getPlaybackState();
        return state != null && state.getState() == PlaybackState.STATE_PLAYING;
    }

    private MediaController find() {
        try {
            MediaSessionManager manager = context.getSystemService(MediaSessionManager.class);
            for (MediaController controller : manager.getActiveSessions(
                    new ComponentName(context, MediaAccessService.class))) {
                if (PACKAGE.equals(controller.getPackageName())) return controller;
            }
        } catch (SecurityException e) {
            message("Нажмите «Разрешить управление Spotify» в приложении");
        }
        return null;
    }

    // как кнопка на гарнитуре, только адресно для Spotify
    private void sendKey(int code) {
        for (int action : new int[]{KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP}) {
            context.sendBroadcast(new Intent(Intent.ACTION_MEDIA_BUTTON)
                    .setPackage(PACKAGE)
                    .putExtra(Intent.EXTRA_KEY_EVENT, new KeyEvent(action, code)));
        }
    }

    // https://open.spotify.com/playlist/ID?si=... превращаем в spotify:playlist:ID
    private String playlistUri() {
        String link = context.getSharedPreferences("app", Context.MODE_PRIVATE)
                .getString("playlist", "");
        if (link.startsWith("spotify:")) return link;
        if (link.isEmpty()) return "";
        Uri uri = Uri.parse(link);
        int i = uri.getPathSegments().indexOf("playlist");
        if (i < 0 || i + 1 >= uri.getPathSegments().size()) return "";
        return "spotify:playlist:" + uri.getPathSegments().get(i + 1);
    }

    private void message(String text) {
        Toast.makeText(context, text, Toast.LENGTH_LONG).show();
    }
}
