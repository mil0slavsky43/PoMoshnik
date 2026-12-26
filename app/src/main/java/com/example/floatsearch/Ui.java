package com.example.floatsearch;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebView;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.SeekBar;
import android.widget.TextView;

/** Общее оформление всех окон. */
class Ui {
    static final int BACKGROUND = Color.parseColor("#121318");
    static final int SURFACE = Color.parseColor("#1B1D25");
    static final int BUTTON = Color.parseColor("#282B36");
    static final int ACCENT = Color.parseColor("#7C5CFF");
    static final int TEXT = Color.parseColor("#F2F2F7");
    static final int MUTED = Color.parseColor("#9A9DAB");

    static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    static GradientDrawable shape(Context context, int color, int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(context, radius));
        return shape;
    }

    static GradientDrawable card(Context context) {
        GradientDrawable card = shape(context, SURFACE, 24);
        card.setStroke(dp(context, 1), BUTTON);
        return card;
    }

    static TextView header(Context context, String text) {
        TextView view = new TextView(context);
        view.setText(text.toUpperCase());
        view.setTextSize(12);
        view.setLetterSpacing(0.1f);
        view.setTag("header");
        view.setPadding(dp(context, 4), dp(context, 14), 0, dp(context, 4));
        return view;
    }

    static void primary(Button button) {
        fill(button, ACCENT);
    }

    private static void fill(Button button, int color) {
        Context context = button.getContext();
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x40FFFFFF),
                shape(context, color, 14), null));
        button.setStateListAnimator(null);
    }

    /** Красит все элементы внутри view. Саму веб-страницу не трогает. */
    static void style(View view) {
        Context context = view.getContext();
        if (view instanceof WebView) return;
        if (view instanceof SeekBar) {
            SeekBar bar = (SeekBar) view;
            bar.setProgressTintList(ColorStateList.valueOf(ACCENT));
            bar.setThumbTintList(ColorStateList.valueOf(ACCENT));
            bar.setProgressBackgroundTintList(ColorStateList.valueOf(MUTED));
            bar.setPadding(dp(context, 12), dp(context, 8), dp(context, 12), dp(context, 8));
        } else if (view instanceof CompoundButton) {
            CompoundButton box = (CompoundButton) view;
            box.setTextColor(TEXT);
            box.setButtonTintList(ColorStateList.valueOf(ACCENT));
        } else if (view instanceof EditText) {
            EditText edit = (EditText) view;
            edit.setTextColor(TEXT);
            edit.setHintTextColor(MUTED);
            edit.setBackground(shape(context, BUTTON, 14));
            edit.setPadding(dp(context, 14), dp(context, 10), dp(context, 14), dp(context, 10));
        } else if (view instanceof Button) {
            Button button = (Button) view;
            button.setAllCaps(false);
            button.setTextColor(new ColorStateList(
                    new int[][]{{-android.R.attr.state_enabled}, {}}, new int[]{MUTED, TEXT}));
            fill(button, BUTTON);
            ViewGroup.LayoutParams params = button.getLayoutParams();
            if (params instanceof ViewGroup.MarginLayoutParams) {
                int gap = dp(context, 3);
                ((ViewGroup.MarginLayoutParams) params).setMargins(gap, gap, gap, gap);
                button.setLayoutParams(params);
            }
        } else if (view instanceof TextView) {
            ((TextView) view).setTextColor("header".equals(view.getTag()) ? MUTED : TEXT);
        } else if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) style(group.getChildAt(i));
        }
    }
}
