package com.example.floatsearch;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.app.ActivityOptions;
import android.content.Intent;
import android.graphics.Rect;
import android.util.DisplayMetrics;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.net.Uri;
import android.os.IBinder;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class OverlayService extends Service {
    private WindowManager wm;
    private WindowManager.LayoutParams params;
    private LinearLayout root;
    private TextView bubble, close;
    private EditText input;
    private LinearLayout panel;
    private ScrollView scroll;
    private SearchWindow results;
    private SpotifyControl spotify;
    private LinearLayout obs;
    private Button record, pause;

    @Override
    public IBinder onBind(Intent intent) { return null; }

    @Override
    public void onCreate() {
        super.onCreate();
        NotificationChannel channel = new NotificationChannel(
                "overlay", "Плавающий поиск", NotificationManager.IMPORTANCE_LOW);
        getSystemService(NotificationManager.class).createNotificationChannel(channel);
        startForeground(1, new Notification.Builder(this, "overlay")
                .setContentTitle("Плавающий поиск включён")
                .setSmallIcon(android.R.drawable.ic_menu_search)
                .build());

        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        spotify = new SpotifyControl(this);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        root.setBackground(Ui.card(this));

        bubble = button("🔍");
        input = new EditText(this);
        input.setHint("Поиск в Google");
        input.setTextColor(Color.BLACK);
        input.setHintTextColor(Color.GRAY);
        input.setSingleLine(true);
        input.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        input.setOnEditorActionListener((v, action, event) -> {
            search();
            return true;
        });
        close = button("✕");
        close.setOnClickListener(v -> collapse());

        TextView menu = button("☰");
        menu.setOnClickListener(v -> toggleMenu());
        root.addView(bar);
        bar.addView(bubble);
        bar.addView(menu);
        bar.addView(input, new LinearLayout.LayoutParams(dp(220), dp(56)));
        bar.addView(close);
        panel = buildPanel();
        scroll = new ScrollView(this) {
            @Override
            protected void onMeasure(int width, int height) {
                int max = getResources().getDisplayMetrics().heightPixels * 6 / 10;
                super.onMeasure(width, MeasureSpec.makeMeasureSpec(max, MeasureSpec.AT_MOST));
            }
        };
        scroll.addView(panel);
        scroll.setVisibility(View.GONE);
        root.addView(scroll, new LinearLayout.LayoutParams(dp(280), LinearLayout.LayoutParams.WRAP_CONTENT));
        input.setVisibility(View.GONE);
        close.setVisibility(View.GONE);

        params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.START;
        params.x = dp(8);
        params.y = dp(120);

        bubble.setOnTouchListener(new View.OnTouchListener() {
            private float downX, downY;
            private int startX, startY;
            private boolean moved;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        downX = e.getRawX();
                        downY = e.getRawY();
                        startX = params.x;
                        startY = params.y;
                        moved = false;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        float dx = e.getRawX() - downX, dy = e.getRawY() - downY;
                        if (Math.abs(dx) > dp(8) || Math.abs(dy) > dp(8)) moved = true;
                        if (moved) {
                            params.x = startX + (int) dx;
                            params.y = startY + (int) dy;
                            wm.updateViewLayout(root, params);
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (!moved) {
                            if (input.getVisibility() == View.GONE) expand();
                            else search();
                        }
                        return true;
                }
                return false;
            }
        });

        Ui.style(root);
        wm.addView(root, params);
        results = new SearchWindow(this, wm);
    }

    private LinearLayout buildPanel() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(12), 0, dp(12), dp(12));

        box.addView(Ui.header(this, "Приложения"));
        LinearLayout first = row(box, 76);
        tile(first, "🎧\nSpotify", "#1F6F43", () -> openInWindow("Spotify", "com.spotify.music"));
        tile(first, "🎬\nTikTok", "#8A2A52", () ->
                openInWindow("TikTok", "com.zhiliaoapp.musically", "com.ss.android.ugc.trill"));
        LinearLayout second = row(box, 76);
        tile(second, "▶\nYouTube", "#8C2B2B", () -> openLink("YouTube", "https://www.youtube.com"));
        tile(second, "💬\nTwitch", "#553A99", () -> openLink("Twitch", "https://www.twitch.tv"));
        tile(second, "📊\nD2PT", "#7A4A1E", () -> openLink("D2PT", "https://dota2protracker.com"));

        box.addView(Ui.header(this, "Плеер"));
        LinearLayout media = row(box, 52);
        tile(media, "⏯  Пауза", null, () -> spotify.toggle());
        tile(media, "⏭  Дальше", null, () -> spotify.next());

        box.addView(Ui.header(this, "Запись экрана"));
        obs = buildObsMenu();
        obs.setVisibility(View.GONE);
        LinearLayout recording = row(box, 52);
        tile(recording, "⏺  OBS", null, () -> {
            obs.setVisibility(obs.getVisibility() == View.GONE ? View.VISIBLE : View.GONE);
            refreshRecordButtons();
            wm.updateViewLayout(root, params);
        });
        box.addView(obs);
        return box;
    }

    private LinearLayout row(LinearLayout box, int height) {
        LinearLayout row = new LinearLayout(this);
        box.addView(row, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(height)));
        return row;
    }

    private void tile(LinearLayout row, String text, String color, Runnable action) {
        Button tile = new Button(this);
        tile.setText(text);
        tile.setPadding(0, 0, 0, 0);
        if (color != null) tile.setTag(Color.parseColor(color));
        tile.setOnClickListener(v -> action.run());
        row.addView(tile, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1));
    }

    private LinearLayout buildObsMenu() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        SharedPreferences prefs = getSharedPreferences("app", MODE_PRIVATE);

        record = new Button(this);
        record.setOnClickListener(v -> {
            if (RecordService.running) {
                stopService(new Intent(this, RecordService.class));
                toggleMenu();
            } else {
                toggleMenu();
                startActivity(new Intent(this, CaptureActivity.class)
                        .putExtra("mic", prefs.getBoolean("rec_mic", false))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            }
        });

        pause = new Button(this);
        pause.setOnClickListener(v -> {
            startService(new Intent(this, RecordService.class).setAction("pause"));
            toggleMenu();
        });

        CheckBox mic = new CheckBox(this);
        mic.setText("Писать микрофон");
        mic.setTextColor(Color.BLACK);
        mic.setChecked(prefs.getBoolean("rec_mic", false));
        mic.setOnCheckedChangeListener((v, checked) ->
                prefs.edit().putBoolean("rec_mic", checked).apply());

        box.addView(record);
        box.addView(pause);
        box.addView(mic);
        box.addView(option(prefs, "rec_res", "Качество: ", "p", new int[]{1080, 720, 480}));
        box.addView(option(prefs, "rec_fps", "Кадры: ", " FPS", new int[]{30, 60}));
        box.addView(option(prefs, "rec_mbps", "Битрейт: ", " Мбит/с", new int[]{8, 12, 4}));
        return box;
    }

    // кнопка, которая по нажатию переключает значение настройки по кругу
    private Button option(SharedPreferences prefs, String key, String title, String unit, int[] values) {
        Button button = new Button(this);
        button.setAllCaps(false);
        button.setText(title + prefs.getInt(key, values[0]) + unit);
        button.setOnClickListener(v -> {
            int current = prefs.getInt(key, values[0]);
            int index = 0;
            for (int i = 0; i < values.length; i++) {
                if (values[i] == current) index = i;
            }
            int chosen = values[(index + 1) % values.length];
            prefs.edit().putInt(key, chosen).apply();
            button.setText(title + chosen + unit);
        });
        return button;
    }

    private void refreshRecordButtons() {
        record.setText(RecordService.running ? "⏹ Остановить запись" : "⏺ Начать запись");
        pause.setText(RecordService.paused ? "▶ Продолжить" : "⏸ Пауза");
        pause.setEnabled(RecordService.running);
    }

    private void openLink(String title, String url) {
        toggleMenu();
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Exception e) {
            Toast.makeText(this, "Не удалось открыть " + title, Toast.LENGTH_SHORT).show();
        }
    }

    // просим систему открыть чужое приложение небольшим окном
    private void openInWindow(String title, String... packages) {
        toggleMenu();
        Intent intent = null;
        for (String name : packages) {
            intent = getPackageManager().getLaunchIntentForPackage(name);
            if (intent != null) break;
        }
        if (intent == null) {
            Toast.makeText(this, title + " не установлен", Toast.LENGTH_SHORT).show();
            return;
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

        DisplayMetrics screen = getResources().getDisplayMetrics();
        int width = screen.widthPixels * 6 / 10;
        int height = screen.heightPixels / 2;
        int left = screen.widthPixels - width - dp(8);
        int top = screen.heightPixels / 4;
        ActivityOptions options = ActivityOptions.makeBasic();
        options.setLaunchBounds(new Rect(left, top, left + width, top + height));
        try {
            // 5 = режим свободного окна; метод скрытый и есть не на всех прошивках
            ActivityOptions.class.getMethod("setLaunchWindowingMode", int.class).invoke(options, 5);
        } catch (Exception ignored) { }
        try {
            startActivity(intent, options.toBundle());
        } catch (Exception e) {
            Toast.makeText(this, "Не удалось открыть " + title, Toast.LENGTH_SHORT).show();
        }
    }

    private void toggleMenu() {
        if (scroll.getVisibility() == View.GONE) {
            obs.setVisibility(View.GONE);
            scroll.setVisibility(View.VISIBLE);
        } else {
            scroll.setVisibility(View.GONE);
        }
        wm.updateViewLayout(root, params);
    }

    private void expand() {
        input.setVisibility(View.VISIBLE);
        close.setVisibility(View.VISIBLE);
        params.x = dp(8);
        params.flags = 0; // окно получает фокус, чтобы открылась клавиатура
        wm.updateViewLayout(root, params);
        input.requestFocus();
        input.postDelayed(() -> keyboard().showSoftInput(input, 0), 200);
    }

    private void collapse() {
        keyboard().hideSoftInputFromWindow(input.getWindowToken(), 0);
        input.setText("");
        input.setVisibility(View.GONE);
        close.setVisibility(View.GONE);
        params.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
        wm.updateViewLayout(root, params);
    }

    private void search() {
        String query = input.getText().toString().trim();
        if (query.isEmpty()) return;
        collapse();
        results.show("https://www.google.com/search?q=" + Uri.encode(query));
    }

    private InputMethodManager keyboard() {
        return (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
    }

    private TextView button(String text) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(22);
        view.setTextColor(Color.DKGRAY);
        view.setGravity(Gravity.CENTER);
        view.setLayoutParams(new LinearLayout.LayoutParams(dp(56), dp(56)));
        return view;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    public void onDestroy() {
        if (results != null) results.hide();
        if (root != null) wm.removeView(root);
        super.onDestroy();
    }
}
