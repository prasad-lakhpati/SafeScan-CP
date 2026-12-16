package com.safescan.android.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;

import com.safescan.android.R;
import com.safescan.android.security.SecureTokenStorage;
import com.safescan.android.ui.main.MainActivity;

public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            SecureTokenStorage storage = new SecureTokenStorage(this);
            Intent next;
            if (storage.isLoggedIn()) {
                next = new Intent(this, MainActivity.class);
            } else if (!storage.isOnboardingDone()) {
                next = new Intent(this, OnboardingActivity.class);
            } else {
                next = new Intent(this, LoginActivity.class);
            }
            startActivity(next);
            finish();
        }, 900);
    }
}
