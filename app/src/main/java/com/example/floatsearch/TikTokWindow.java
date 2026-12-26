package com.example.floatsearch;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.WindowManager;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.LinearLayout;

class TikTokWindow {
    private static final int[] INTERVALS = {10, 15, 30, 60};

    private final Context context;
    private final WindowManager wm;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private LinearLayout root;
    private WebView web;
    private boolean sound;
    private int interval = 1;

    TikTokWindow(Context context, WindowManager wm) {
        this.context = context;
        this.wm = wm;
    }

    boolean isShown() { return root != null; }

    @SuppressLint("SetJavaScriptEnabled")
    void show() {
        if (root != null) return;
        sound = false;

        web = new WebView(context);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setMediaPlaybackRequiresUserGesture(false);
        web.getSettings().setUserAgentString(
                web.getSettings().getUserAgentString().replace("; wv", ""));
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                // не даём странице перекинуть нас в приложение TikTok или магазин
                String scheme = request.getUrl().getScheme();
                return !"https".equals(scheme);
            }
        });
        web.loadUrl("https://www.tiktok.com/foryou");

        Button mute = button("🔇");
        mute.setOnClickListener(v -> {
            sound = !sound;
            mute.setText(sound ? "🔊" : "🔇");
            applySound();
        });
        Button speed = button(INTERVALS[interval] + "с");
        speed.setOnClickListener(v -> {
            interval = (interval + 1) % INTERVALS.length;
            speed.setText(INTERVALS[interval] + "с");
            handler.removeCallbacks(next);
            handler.postDelayed(next, INTERVALS[interval] * 1000L);
        });
        Button close = button("✕");
        close.setOnClickListener(v -> hide());

        LinearLayout controls = new LinearLayout(context);
        controls.addView(mute, new LinearLayout.LayoutParams(0, dp(44), 1));
        controls.addView(speed, new LinearLayout.LayoutParams(0, dp(44), 1));
        controls.addView(close, new LinearLayout.LayoutParams(0, dp(44), 1));

        root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.BLACK);
        root.addView(web, new LinearLayout.LayoutParams(dp(180), dp(300)));
        root.addView(controls, new LinearLayout.LayoutParams(dp(180), dp(44)));

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.END | Gravity.CENTER_VERTICAL;
        wm.addView(root, params);

        handler.post(keepSound);
        handler.postDelayed(next, INTERVALS[interval] * 1000L);
    }

    void hide() {
        if (root == null) return;
        handler.removeCallbacks(keepSound);
        handler.removeCallbacks(next);
        wm.removeView(root);
        web.destroy();
        root = null;
        web = null;
    }

    // TikTok подменяет видео при листании, поэтому звук выставляем постоянно
    private final Runnable keepSound = new Runnable() {
        @Override
        public void run() {
            applySound();
            handler.postDelayed(this, 500);
        }
    };

    private void applySound() {
        web.evaluateJavascript("document.querySelectorAll('video').forEach(function(v){v.muted="
                + !sound + ";});", null);
    }

    // свайп вверх, как пальцем
    private final Runnable next = new Runnable() {
        @Override
        public void run() {
            float x = web.getWidth() / 2f;
            float from = web.getHeight() * 0.8f, to = web.getHeight() * 0.2f;
            long start = SystemClock.uptimeMillis();
            touch(start, start, MotionEvent.ACTION_DOWN, x, from);
            for (int i = 1; i <= 8; i++) {
                touch(start, start + i * 15, MotionEvent.ACTION_MOVE, x, from + (to - from) * i / 8);
            }
            touch(start, start + 135, MotionEvent.ACTION_UP, x, to);
            handler.postDelayed(this, INTERVALS[interval] * 1000L);
        }
    };

    private void touch(long down, long time, int action, float x, float y) {
        MotionEvent event = MotionEvent.obtain(down, time, action, x, y, 0);
        web.dispatchTouchEvent(event);
        event.recycle();
    }

    private Button button(String text) {
        Button button = new Button(context);
        button.setText(text);
        return button;
    }

    private int dp(int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}
