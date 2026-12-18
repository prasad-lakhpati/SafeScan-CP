package com.safescan.android.util;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.provider.Settings;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.Interpolator;
import android.view.animation.PathInterpolator;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.List;

/**
 * Purely visual animation, typography gradient, insets, and dark-theme helpers.
 * Contains zero business logic, networking, or state management.
 */
public final class UiMotion {

    public static final int DUR_FAST = 140;
    public static final int DUR_BASE = 260;
    public static final int DUR_SLOW = 520;
    public static final int DUR_AMBIENT = 12000;

    public static final Interpolator EASE_OUT = new PathInterpolator(0.22f, 1f, 0.36f, 1f);
    public static final Interpolator EASE_INOUT = new PathInterpolator(0.65f, 0f, 0.35f, 1f);

    private static final String UI_PREFS = "safescan_ui_prefs";
    private static final String KEY_NIGHT_MODE = "night_mode";

    private UiMotion() {
    }

    public static void applySavedTheme(Context context) {
        // Dark-only "Signal in the Dark" design system; keep preference storage intact.
        context.getApplicationContext().getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE);
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
    }

    public static void toggleTheme(Context context) {
        SharedPreferences prefs = context.getApplicationContext()
                .getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE);
        prefs.edit().putInt(KEY_NIGHT_MODE, AppCompatDelegate.MODE_NIGHT_YES).apply();
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
    }

    public static boolean isReduced(Context context) {
        if (context == null) return false;
        try {
            float scale = Settings.Global.getFloat(
                    context.getContentResolver(),
                    Settings.Global.ANIMATOR_DURATION_SCALE,
                    1f);
            return scale == 0f;
        } catch (Exception ignored) {
            return false;
        }
    }

    public static void applyEdgeToEdge(Activity activity, View root) {
        if (activity == null || root == null) return;
        WindowCompat.setDecorFitsSystemWindows(activity.getWindow(), false);
        final int padLeft = root.getPaddingLeft();
        final int padTop = root.getPaddingTop();
        final int padRight = root.getPaddingRight();
        final int padBottom = root.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            androidx.core.graphics.Insets sys = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(
                    padLeft + sys.left,
                    padTop + sys.top,
                    padRight + sys.right,
                    padBottom + sys.bottom
            );
            return insets;
        });
    }

    public static void applyGradientText(TextView tv, int... colors) {
        if (tv == null || colors == null || colors.length < 2) return;
        tv.post(() -> {
            float w = tv.getPaint().measureText(tv.getText().toString());
            if (w <= 0f) w = tv.getWidth();
            if (w <= 0f) return;
            Shader shader = new LinearGradient(0, 0, w, 0, colors, null, Shader.TileMode.CLAMP);
            tv.getPaint().setShader(shader);
            tv.invalidate();
        });
    }

    public static void animateCounter(TextView targetView, long targetValue) {
        countUp(targetView, 0L, targetValue);
    }

    public static void countUp(TextView targetView, long from, long to) {
        if (targetView == null) return;
        if (isReduced(targetView.getContext()) || to <= from) {
            targetView.setText(String.valueOf(to));
            return;
        }
        ValueAnimator animator = ValueAnimator.ofInt((int) from, (int) Math.min(to, Integer.MAX_VALUE));
        animator.setDuration(DUR_SLOW);
        animator.setInterpolator(EASE_OUT);
        animator.addUpdateListener(anim -> targetView.setText(String.valueOf(anim.getAnimatedValue())));
        animator.start();
    }

    public static void fadeInSlideUp(View view, long delayMs) {
        if (view == null) return;
        if (isReduced(view.getContext())) {
            view.setAlpha(1f);
            view.setTranslationY(0f);
            return;
        }
        float dy = 16f * view.getResources().getDisplayMetrics().density;
        view.setAlpha(0f);
        view.setTranslationY(dy);
        view.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(delayMs)
                .setDuration(DUR_BASE)
                .setInterpolator(EASE_OUT)
                .start();
    }

    public static void staggerIn(List<View> views) {
        if (views == null) return;
        for (int i = 0; i < views.size(); i++) {
            fadeInSlideUp(views.get(i), i * 50L);
        }
    }

    public static void shake(View view) {
        if (view == null || isReduced(view.getContext())) return;
        float d = view.getResources().getDisplayMetrics().density;
        ObjectAnimator anim = ObjectAnimator.ofFloat(
                view, "translationX",
                0f, -6f * d, 6f * d, -5f * d, 5f * d, -2f * d, 0f);
        anim.setDuration(320);
        anim.setInterpolator(EASE_OUT);
        anim.start();
        view.performHapticFeedback(HapticFeedbackConstants.REJECT);
    }

    public static void pulse(View view) {
        if (view == null || isReduced(view.getContext())) return;
        view.animate()
                .scaleX(1.04f)
                .scaleY(1.04f)
                .setDuration(DUR_FAST)
                .setInterpolator(EASE_OUT)
                .withEndAction(() -> view.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(DUR_BASE)
                        .setInterpolator(EASE_OUT)
                        .start())
                .start();
    }

    public static void press(View view) {
        if (view == null) return;
        view.setOnTouchListener((v, event) -> {
            if (isReduced(v.getContext())) return false;
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    v.animate().scaleX(0.96f).scaleY(0.96f)
                            .setDuration(100).setInterpolator(EASE_OUT).start();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.animate().scaleX(1f).scaleY(1f)
                            .setDuration(DUR_BASE).setInterpolator(EASE_OUT).start();
                    break;
            }
            return false;
        });
    }
}
