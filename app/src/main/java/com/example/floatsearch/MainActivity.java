package com.example.floatsearch;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

public class MainActivity extends Activity {
    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        if (request != 2 || result != RESULT_OK || data == null || data.getData() == null) return;
        Uri tree = data.getData();
        getContentResolver().takePersistableUriPermission(tree, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        getSharedPreferences("app", MODE_PRIVATE).edit()
                .putString("music_folder", tree.toString()).apply();
        Toast.makeText(this, "Папка сохранена", Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 200, 48, 48);

        Button start = new Button(this);
        start.setText("Включить плавающий поиск");
        start.setOnClickListener(v -> {
            if (!Settings.canDrawOverlays(this)) {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName())));
                return;
            }
            startForegroundService(new Intent(this, OverlayService.class));
        });

        Button stop = new Button(this);
        stop.setText("Выключить");
        stop.setOnClickListener(v -> stopService(new Intent(this, OverlayService.class)));

        Button folder = new Button(this);
        folder.setText("Выбрать папку с музыкой");
        folder.setOnClickListener(v ->
                startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE), 2));
        layout.addView(folder);

        EditText playlist = new EditText(this);
        playlist.setHint("Ссылка на плейлист Spotify");
        playlist.setSingleLine(true);
        playlist.setText(getSharedPreferences("app", MODE_PRIVATE).getString("playlist", ""));
        Button save = new Button(this);
        save.setText("Сохранить плейлист");
        save.setOnClickListener(v -> {
            getSharedPreferences("app", MODE_PRIVATE).edit()
                    .putString("playlist", playlist.getText().toString().trim()).apply();
            Toast.makeText(this, "Сохранено", Toast.LENGTH_SHORT).show();
        });
        Button access = new Button(this);
        access.setText("Разрешить управление Spotify");
        access.setOnClickListener(v ->
                startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
        layout.addView(playlist);
        layout.addView(save);
        layout.addView(access);
        layout.addView(start);
        layout.addView(stop);
        setContentView(layout);

        String mic = "android.permission.RECORD_AUDIO";
        requestPermissions(Build.VERSION.SDK_INT >= 33
                ? new String[]{"android.permission.POST_NOTIFICATIONS", mic}
                : new String[]{mic}, 1);
    }
}
