package com.safescan.android.ui.auth;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewAnimationUtils;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.splashscreen.SplashScreen;

import com.safescan.android.R;
import com.safescan.android.security.SecureTokenStorage;
import com.safescan.android.ui.main.MainActivity;
import com.safescan.android.ui.widget.SplashLogoView;
import com.safescan.android.util.UiMotion;

public class SplashActivity extends AppCompatActivity {

    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean navigated = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SplashScreen splashScreen = SplashScreen.installSplashScreen(this);
        super.onCreate(savedInstanceState);
        splashScreen.setOnExitAnimationListener(provider -> {
            View iconView = provider.getIconView();
            ObjectAnimator fadeOut = ObjectAnimator.ofFloat(iconView, View.ALPHA, 1f, 0f);
            fadeOut.setDuration(120);
            fadeOut.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    provider.remove();
                }
            });
            fadeOut.start();
        });

        setContentView(R.layout.activity_splash);
        View root = findViewById(R.id.splashRoot);
        UiMotion.applyEdgeToEdge(this, root);

        SplashLogoView logoView = findViewById(R.id.splashLogoView);
        TextView tvAppName = findViewById(R.id.tvAppName);
        TextView tvTagline = findViewById(R.id.tvTagline);

        UiMotion.applyGradientText(tvAppName, 0xFFF5F5F7, 0xFF9E9EA9);

        boolean reduced = UiMotion.isReduced(this);
        logoView.post(() -> logoView.play(() -> {
            if (!isFinishing() && !navigated) {
                navigateNext(root, logoView);
            }
        }));

        if (reduced) {
            tvAppName.setAlpha(1f);
            tvTagline.setAlpha(1f);
            handler.postDelayed(() -> navigateNext(root, logoView), 1200);
        } else {
            tvAppName.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setStartDelay(1200)
                    .setDuration(380)
                    .setInterpolator(UiMotion.EASE_OUT)
                    .start();

            tvTagline.animate()
                    .alpha(1f)
                    .setStartDelay(1400)
                    .setDuration(340)
                    .setInterpolator(UiMotion.EASE_OUT)
                    .start();

            handler.postDelayed(() -> navigateNext(root, logoView), 1950);
        }
    }

    private void navigateNext(View root, View centerView) {
        if (navigated || isFinishing()) return;
        navigated = true;

        SecureTokenStorage storage = new SecureTokenStorage(this);
        Intent next;
        if (storage.isLoggedIn()) {
            next = new Intent(this, MainActivity.class);
        } else if (!storage.isOnboardingDone()) {
            next = new Intent(this, OnboardingActivity.class);
        } else {
            next = new Intent(this, LoginActivity.class);
        }

        if (!UiMotion.isReduced(this) && root.isAttachedToWindow()) {
            int cx = (centerView.getLeft() + centerView.getRight()) / 2;
            int cy = (centerView.getTop() + centerView.getBottom()) / 2;
            float maxR = (float) Math.hypot(root.getWidth(), root.getHeight());
            Animator reveal = ViewAnimationUtils.createCircularReveal(root, cx, cy, maxR, 0f);
            reveal.setDuration(260);
            reveal.setInterpolator(UiMotion.EASE_OUT);
            reveal.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    startActivity(next);
                    overridePendingTransition(R.anim.screen_enter, R.anim.screen_exit);
                    finish();
                }
            });
            reveal.start();
        } else {
            startActivity(next);
            overridePendingTransition(R.anim.screen_enter, R.anim.screen_exit);
            finish();
        }
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
