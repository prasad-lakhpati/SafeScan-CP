package com.safescan.android.ui.auth;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.safescan.android.R;
import com.safescan.android.security.SecureTokenStorage;

public class OnboardingActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_onboarding);

        findViewById(R.id.btnGetStarted).setOnClickListener(v -> {
            new SecureTokenStorage(this).setOnboardingDone(true);
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });
    }
}
