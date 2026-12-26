package com.example.floatsearch;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

class SearchWindow {
    private final Context context;
    private final WindowManager wm;
    private LinearLayout root;
    private WebView web;
    private WindowManager.LayoutParams params;

    SearchWindow(Context context, WindowManager wm) {
        this.context = context;
        this.wm = wm;
    }

    @SuppressLint("SetJavaScriptEnabled")
    void show(String url) {
        if (root != null) {
            web.loadUrl(url);
            return;
        }
        web = new WebView(context);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                // всё открываем в этом же окне, ссылки на другие приложения игнорируем
                return !"https".equals(request.getUrl().getScheme());
            }
        });

        Button back = button("◀");
        back.setOnClickListener(v -> {
            if (web.canGoBack()) web.goBack();
        });
        Button close = button("✕");
        close.setOnClickListener(v -> hide());

        LinearLayout controls = new LinearLayout(context);
        controls.addView(back, new LinearLayout.LayoutParams(0, dp(44), 1));
        controls.addView(close, new LinearLayout.LayoutParams(0, dp(44), 1));
        TextView corner = handle("⤡");
        corner.setOnTouchListener(drag(true));

        TextView title = handle("≡ Поиск");
        title.setOnTouchListener(drag(false));

        DisplayMetrics screen = context.getResources().getDisplayMetrics();
        root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.WHITE);
        root.addView(title, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(32)));
        root.addView(controls);
        root.addView(web, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        root.addView(corner, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(36)));

        params = new WindowManager.LayoutParams(
                screen.widthPixels * 9 / 10,
                screen.heightPixels * 6 / 10,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                        | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.START;
        params.x = screen.widthPixels / 20;
        params.y = screen.heightPixels / 5;
        params.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE;
        Ui.style(root);
        root.setBackground(Ui.shape(context, Ui.SURFACE, 20));
        root.setClipToOutline(true);
        wm.addView(root, params);
        web.loadUrl(url);
    }

    void hide() {
        if (root == null) return;
        wm.removeView(root);
        web.destroy();
        root = null;
        web = null;
    }

    private TextView handle(String text) {
        TextView view = new TextView(context);
        view.setText(text);
        view.setTextSize(18);
        view.setTextColor(Color.WHITE);
        view.setBackgroundColor(Ui.SURFACE);
        view.setGravity(text.equals("⤡") ? Gravity.END | Gravity.CENTER_VERTICAL : Gravity.CENTER);
        view.setPadding(0, 0, dp(12), 0);
        return view;
    }

    // верхняя полоса двигает окно, нижняя меняет размер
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
                        params.width = Math.max(dp(200), Math.min(screen.widthPixels, startW + dx));
                        params.height = Math.max(dp(220), Math.min(screen.heightPixels, startH + dy));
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

    private Button button(String text) {
        Button button = new Button(context);
        button.setText(text);
        return button;
    }

    private int dp(int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}
