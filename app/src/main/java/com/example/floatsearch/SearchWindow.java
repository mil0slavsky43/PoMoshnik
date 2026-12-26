package com.example.floatsearch;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.WindowManager;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.LinearLayout;

class SearchWindow {
    private final Context context;
    private final WindowManager wm;
    private LinearLayout root;
    private WebView web;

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

        DisplayMetrics screen = context.getResources().getDisplayMetrics();
        root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.WHITE);
        root.addView(controls);
        root.addView(web, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                screen.widthPixels * 9 / 10,
                screen.heightPixels * 6 / 10,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                        | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        params.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE;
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

    private Button button(String text) {
        Button button = new Button(context);
        button.setText(text);
        return button;
    }

    private int dp(int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}
