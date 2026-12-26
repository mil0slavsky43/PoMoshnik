package com.example.floatsearch;

import android.content.Context;
import android.database.Cursor;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.PowerManager;
import android.provider.DocumentsContract;
import android.provider.DocumentsContract.Document;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Играет файлы из выбранной папки. Своя громкость не влияет на другие приложения. */
class MusicPlayer {
    private final Context context;
    private final Runnable onChange;
    private final List<Uri> tracks = new ArrayList<>();
    private MediaPlayer player;
    private String folder = "";
    private int index;
    private int failures;

    MusicPlayer(Context context, Runnable onChange) {
        this.context = context;
        this.onChange = onChange;
    }

    boolean isPlaying() {
        return player != null && player.isPlaying();
    }

    void toggle() {
        if (player == null) {
            if (load()) start();
        } else if (player.isPlaying()) {
            player.pause();
        } else {
            player.start();
        }
        onChange.run();
    }

    void next() {
        if (player == null) {
            toggle();
            return;
        }
        index = (index + 1) % tracks.size();
        start();
    }

    void applyVolume() {
        if (player == null) return;
        float level = context.getSharedPreferences("app", Context.MODE_PRIVATE)
                .getInt("music_volume", 50) / 100f;
        // квадрат делает ползунок ровнее на слух
        player.setVolume(level * level, level * level);
    }

    void release() {
        if (player != null) player.release();
        player = null;
    }

    private boolean load() {
        String saved = context.getSharedPreferences("app", Context.MODE_PRIVATE)
                .getString("music_folder", "");
        if (saved.isEmpty()) {
            message("Сначала выберите папку с музыкой в приложении");
            return false;
        }
        if (!saved.equals(folder)) index = 0;
        folder = saved;
        tracks.clear();
        Uri tree = Uri.parse(saved);
        Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(
                tree, DocumentsContract.getTreeDocumentId(tree));
        String[] columns = {Document.COLUMN_DOCUMENT_ID, Document.COLUMN_MIME_TYPE};
        try (Cursor cursor = context.getContentResolver().query(children, columns, null, null, null)) {
            while (cursor != null && cursor.moveToNext()) {
                String type = cursor.getString(1);
                if (type != null && type.startsWith("audio/")) {
                    tracks.add(DocumentsContract.buildDocumentUriUsingTree(tree, cursor.getString(0)));
                }
            }
        } catch (Exception e) {
            message("Нет доступа к папке, выберите её заново");
            return false;
        }
        Collections.sort(tracks);
        if (tracks.isEmpty()) {
            message("В папке нет аудиофайлов");
            return false;
        }
        index %= tracks.size();
        failures = 0;
        return true;
    }

    private void start() {
        release();
        player = new MediaPlayer();
        player.setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build());
        player.setWakeMode(context, PowerManager.PARTIAL_WAKE_LOCK);
        player.setOnCompletionListener(p -> next());
        player.setOnPreparedListener(p -> {
            failures = 0;
            p.start();
            onChange.run();
        });
        player.setOnErrorListener((p, what, extra) -> {
            skipBroken();
            return true;
        });
        try {
            player.setDataSource(context, tracks.get(index));
            applyVolume();
            player.prepareAsync();
        } catch (Exception e) {
            skipBroken();
        }
    }

    private void skipBroken() {
        if (++failures >= tracks.size()) {
            release();
            message("Не удалось проиграть файлы из папки");
            onChange.run();
            return;
        }
        index = (index + 1) % tracks.size();
        start();
    }

    private void message(String text) {
        Toast.makeText(context, text, Toast.LENGTH_LONG).show();
    }
}
