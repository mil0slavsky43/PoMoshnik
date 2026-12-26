package com.example.floatsearch;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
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
        SharedPreferences prefs = getSharedPreferences("app", MODE_PRIVATE);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int side = Ui.dp(this, 20);
        layout.setPadding(side, Ui.dp(this, 48), side, side);

        TextView title = new TextView(this);
        title.setText("Поиск");
        title.setTextSize(32);
        TextView subtitle = new TextView(this);
        subtitle.setText("Плавающая панель поверх приложений");
        layout.addView(title);
        layout.addView(subtitle);

        layout.addView(Ui.header(this, "Панель"));
        Button start = add(layout, "Включить панель", () -> {
            if (!Settings.canDrawOverlays(this)) {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName())));
                return;
            }
            startForegroundService(new Intent(this, OverlayService.class));
        });
        add(layout, "Выключить", () -> stopService(new Intent(this, OverlayService.class)));

        layout.addView(Ui.header(this, "Spotify"));
        EditText playlist = new EditText(this);
        playlist.setHint("Ссылка на плейлист");
        playlist.setSingleLine(true);
        playlist.setText(prefs.getString("playlist", ""));
        layout.addView(playlist);
        add(layout, "Сохранить плейлист", () -> {
            prefs.edit().putString("playlist", playlist.getText().toString().trim()).apply();
            Toast.makeText(this, "Сохранено", Toast.LENGTH_SHORT).show();
        });
        add(layout, "Разрешить управление Spotify", () ->
                startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));

        layout.addView(Ui.header(this, "Музыка из файлов"));
        add(layout, "Выбрать папку с музыкой", () ->
                startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE), 2));

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Ui.BACKGROUND);
        scroll.addView(layout);
        setContentView(scroll);
        Ui.style(layout);
        Ui.primary(start);
        subtitle.setTextColor(Ui.MUTED);

        String mic = "android.permission.RECORD_AUDIO";
        requestPermissions(Build.VERSION.SDK_INT >= 33
                ? new String[]{"android.permission.POST_NOTIFICATIONS", mic}
                : new String[]{mic}, 1);
    }

    private Button add(LinearLayout layout, String text, Runnable action) {
        Button button = new Button(this);
        button.setText(text);
        button.setOnClickListener(v -> action.run());
        layout.addView(button, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(this, 52)));
        return button;
    }
}
