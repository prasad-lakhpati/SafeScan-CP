package com.safescan.android.util;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.SharedPreferences;
import android.provider.Settings;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatDelegate;

/**
 * Purely visual animation and Light/Dark appearance helpers.
 * Contains zero business logic, networking, or state management.
 */
public final class UiMotion {

    private static final String UI_PREFS = "safescan_ui_prefs";
    private static final String KEY_NIGHT_MODE = "night_mode";

    private UiMotion() {
    }

    public static void applySavedTheme(Context context) {
        SharedPreferences prefs = context.getApplicationContext()
                .getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE);
        int mode = prefs.getInt(KEY_NIGHT_MODE, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        AppCompatDelegate.setDefaultNightMode(mode);
    }

    public static void toggleTheme(Context context) {
        SharedPreferences prefs = context.getApplicationContext()
                .getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE);
        int current = AppCompatDelegate.getDefaultNightMode();
        int next = (current == AppCompatDelegate.MODE_NIGHT_YES)
                ? AppCompatDelegate.MODE_NIGHT_NO
                : AppCompatDelegate.MODE_NIGHT_YES;
        prefs.edit().putInt(KEY_NIGHT_MODE, next).apply();
        AppCompatDelegate.setDefaultNightMode(next);
    }

    public static void animateCounter(TextView targetView, long targetValue) {
        if (targetView == null) return;
        if (isReducedMotion(targetView.getContext()) || targetValue <= 0) {
            targetView.setText(String.valueOf(targetValue));
            return;
        }
        ValueAnimator animator = ValueAnimator.ofInt(0, (int) Math.min(targetValue, Integer.MAX_VALUE));
        animator.setDuration(360);
        animator.setInterpolator(new DecelerateInterpolator());
        animator.addUpdateListener(anim -> targetView.setText(String.valueOf(anim.getAnimatedValue())));
        animator.start();
    }

    public static void fadeInSlideUp(View view, long delayMs) {
        if (view == null) return;
        if (isReducedMotion(view.getContext())) {
            view.setAlpha(1f);
            view.setTranslationY(0f);
            return;
        }
        view.setAlpha(0f);
        view.setTranslationY(18f);
        view.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(delayMs)
                .setDuration(240)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    private static boolean isReducedMotion(Context context) {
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
}
