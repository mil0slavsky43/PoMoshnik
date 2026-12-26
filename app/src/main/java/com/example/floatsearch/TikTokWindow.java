package com.example.floatsearch;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

class TikTokWindow {
    private static final String FEED = "https://www.tiktok.com/foryou";
    private static final int[] INTERVALS = {10, 15, 30, 60};

    private final Context context;
    private final WindowManager wm;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private LinearLayout root;
    private WebView web;
    private WindowManager.LayoutParams params;
    private boolean sound;
    private boolean loggingIn;
    private int smallX, smallY, smallW, smallH;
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
        loggingIn = false;

        web = createWeb();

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
        Button login = button("Войти");
        login.setAllCaps(false);
        login.setOnClickListener(v -> {
            setLogin(!loggingIn);
            login.setText(loggingIn ? "Готово" : "Войти");
            speed.setEnabled(!loggingIn);
        });
        Button close = button("✕");
        close.setOnClickListener(v -> hide());

        LinearLayout controls = new LinearLayout(context);
        controls.addView(mute, new LinearLayout.LayoutParams(0, dp(44), 1));
        controls.addView(speed, new LinearLayout.LayoutParams(0, dp(44), 1));
        controls.addView(close, new LinearLayout.LayoutParams(0, dp(44), 1));
        TextView corner = handle("⤡");
        corner.setOnTouchListener(drag(true));
        controls.addView(corner, new LinearLayout.LayoutParams(dp(44), dp(44)));

        TextView title = handle("≡ TikTok");
        title.setOnTouchListener(drag(false));

        root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.BLACK);
        root.addView(login, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(44)));
        root.addView(title, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(32)));
        root.addView(web, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        root.addView(controls, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(44)));

        params = new WindowManager.LayoutParams(
                dp(200),
                dp(380),
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.START;
        DisplayMetrics screen = context.getResources().getDisplayMetrics();
        params.x = screen.widthPixels - params.width;
        params.y = Math.max(0, (screen.heightPixels - params.height) / 2);
        Ui.style(root);
        root.setBackground(Ui.shape(context, Ui.SURFACE, 20));
        root.setClipToOutline(true);
        wm.addView(root, params);

        handler.post(keepSound);
        handler.postDelayed(next, INTERVALS[interval] * 1000L);
    }

    @SuppressLint("SetJavaScriptEnabled")
    private WebView createWeb() {
        WebView view = new WebView(context);
        view.getSettings().setJavaScriptEnabled(true);
        view.getSettings().setDomStorageEnabled(true);
        view.getSettings().setMediaPlaybackRequiresUserGesture(false);
        view.getSettings().setUserAgentString(
                view.getSettings().getUserAgentString().replace("; wv", ""));
        view.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest request) {
                // не даём странице перекинуть нас в приложение TikTok или магазин
                return !"https".equals(request.getUrl().getScheme());
            }

            @Override
            public boolean onRenderProcessGone(WebView v, RenderProcessGoneDetail detail) {
                // движок страницы упал: вместо белого экрана открываем окно заново
                handler.post(() -> {
                    hide();
                    show();
                });
                return true;
            }
        });
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(view, true);
        view.loadUrl(FEED);
        return view;
    }

    // перетаскивание: верхняя полоса двигает окно, уголок меняет размер
    private View.OnTouchListener drag(boolean resize) {
        return new View.OnTouchListener() {
            private float downX, downY;
            private int startX, startY, startW, startH;

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) {
                    downX = e.getRawX();
                    downY = e.getRawY();
                    startX = params.x;
                    startY = params.y;
                    startW = params.width;
                    startH = params.height;
                } else if (e.getAction() == MotionEvent.ACTION_MOVE && root != null) {
                    int dx = (int) (e.getRawX() - downX), dy = (int) (e.getRawY() - downY);
                    if (resize) {
                        DisplayMetrics screen = context.getResources().getDisplayMetrics();
                        params.width = Math.max(dp(160), Math.min(screen.widthPixels, startW + dx));
                        params.height = Math.max(dp(240), Math.min(screen.heightPixels, startH + dy));
                    } else {
                        params.x = startX + dx;
                        params.y = startY + dy;
                    }
                    wm.updateViewLayout(root, params);
                }
                return true;
            }
        };
    }

    // вход в аккаунт: большое окно с клавиатурой и без автообновления
    private void setLogin(boolean on) {
        loggingIn = on;
        handler.removeCallbacks(next);
        if (on) {
            smallX = params.x;
            smallY = params.y;
            smallW = params.width;
            smallH = params.height;
            DisplayMetrics screen = context.getResources().getDisplayMetrics();
            params.x = 0;
            params.y = 0;
            params.width = screen.widthPixels;
            params.height = screen.heightPixels * 85 / 100;
            params.flags = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                    | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED;
            web.loadUrl("https://www.tiktok.com/login");
        } else {
            params.x = smallX;
            params.y = smallY;
            params.width = smallW;
            params.height = smallH;
            params.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                    | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED;
            CookieManager.getInstance().flush();
            web.loadUrl(FEED);
            handler.postDelayed(next, INTERVALS[interval] * 1000L);
        }
        params.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE;
        wm.updateViewLayout(root, params);
    }

    void hide() {
        if (root == null) return;
        CookieManager.getInstance().flush();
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

    // свайп на второй ролик давал белый экран, поэтому открываем ленту заново
    private final Runnable next = new Runnable() {
        @Override
        public void run() {
            web.loadUrl(FEED);
            handler.postDelayed(this, INTERVALS[interval] * 1000L);
        }
    };

    private TextView handle(String text) {
        TextView view = new TextView(context);
        view.setText(text);
        view.setTextColor(Color.WHITE);
        view.setGravity(Gravity.CENTER);
        return view;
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
