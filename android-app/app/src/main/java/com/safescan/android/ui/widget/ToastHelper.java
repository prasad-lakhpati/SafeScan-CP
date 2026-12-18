package com.safescan.android.ui.widget;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

import com.safescan.android.R;

/**
 * Styled dark-glass toast helper with semantic accent bar.
 */
public final class ToastHelper {

    public enum Type {
        INFO, SAFE, WARN, DANGER
    }

    private ToastHelper() {
    }

    public static void show(Context context, Type type, String message) {
        if (context == null || message == null) return;
        if (context instanceof Activity && ((Activity) context).isFinishing()) return;

        float d = context.getResources().getDisplayMetrics().density;
        LinearLayout pill = new LinearLayout(context);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setBackgroundResource(R.drawable.bg_toast_glass);
        pill.setPadding(Math.round(14 * d), Math.round(10 * d), Math.round(18 * d), Math.round(10 * d));

        View bar = new View(context);
        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(
                Math.round(3 * d), Math.round(18 * d));
        barLp.setMarginEnd(Math.round(10 * d));
        bar.setLayoutParams(barLp);
        int accent;
        switch (type) {
            case SAFE:
                accent = ContextCompat.getColor(context, R.color.mint);
                break;
            case WARN:
                accent = ContextCompat.getColor(context, R.color.amber);
                break;
            case DANGER:
                accent = ContextCompat.getColor(context, R.color.red);
                break;
            case INFO:
            default:
                accent = ContextCompat.getColor(context, R.color.cyan);
                break;
        }
        bar.setBackgroundColor(accent);
        pill.addView(bar);

        TextView tv = new TextView(context);
        tv.setText(message);
        tv.setTextColor(Color.parseColor("#F5F5F7"));
        tv.setTextSize(13f);
        pill.addView(tv);

        Toast toast = new Toast(context.getApplicationContext());
        toast.setDuration(Toast.LENGTH_SHORT);
        toast.setGravity(Gravity.TOP | Gravity.CENTER_HORIZONTAL, 0, Math.round(52 * d));
        toast.setView(pill);
        toast.show();
    }
}
