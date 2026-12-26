package com.example.floatsearch;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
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

        layout.addView(Ui.header(this, "Как пользоваться"));
        TextView help = new TextView(this);
        help.setText("🔍  поиск Google в окне\n\n☰  приложения, плеер и запись экрана\n\n"
                + "Кнопку 🔍 можно перетаскивать по экрану.");
        help.setTextSize(15);
        help.setBackground(Ui.card(this));
        int inner = Ui.dp(this, 16);
        help.setPadding(inner, inner, inner, inner);
        layout.addView(help);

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
