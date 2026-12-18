package com.safescan.android.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.textfield.TextInputEditText;
import com.safescan.android.R;
import com.safescan.android.data.repository.Resource;
import com.safescan.android.ui.viewmodel.AuthViewModel;
import com.safescan.android.ui.widget.ModuleLoaderView;
import com.safescan.android.ui.widget.QrFrameView;
import com.safescan.android.ui.widget.ToastHelper;
import com.safescan.android.util.UiMotion;

public class RegisterActivity extends AppCompatActivity {

    private AuthViewModel viewModel;
    private TextInputEditText etFullName, etEmail, etMobile, etPassword, etConfirmPassword;
    private Button btnRegister;
    private ModuleLoaderView progressBar;
    private QrFrameView qrCard;
    private View[] strMods;
    private boolean isSubmitting = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        UiMotion.applyEdgeToEdge(this, findViewById(R.id.registerRoot));

        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        qrCard = findViewById(R.id.qrCard);
        etFullName = findViewById(R.id.etFullName);
        etEmail = findViewById(R.id.etEmail);
        etMobile = findViewById(R.id.etMobile);
        etPassword = findViewById(R.id.etPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);
        btnRegister = findViewById(R.id.btnRegister);
        progressBar = findViewById(R.id.progressBar);

        strMods = new View[]{
                findViewById(R.id.strMod1),
                findViewById(R.id.strMod2),
                findViewById(R.id.strMod3),
                findViewById(R.id.strMod4)
        };

        TextView tvTitle = findViewById(R.id.tvTitle);
        UiMotion.applyGradientText(tvTitle, 0xFFF5F5F7, 0xFF9E9EA9);
        qrCard.playMount();

        etPassword.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                updateStrengthMeter(s != null ? s.toString() : "");
            }
        });

        btnRegister.setOnClickListener(v -> attemptRegister());
        findViewById(R.id.tvBackToLogin).setOnClickListener(v -> finish());
    }

    private void updateStrengthMeter(String pass) {
        int score = 0;
        if (pass.length() >= 4) score++;
        if (pass.length() >= 8) score++;
        if (pass.matches(".*[A-Z].*") && pass.matches(".*[0-9].*")) score++;
        if (pass.matches(".*[^a-zA-Z0-9].*")) score++;

        int activeColor;
        if (score <= 1) activeColor = ContextCompat.getColor(this, R.color.red);
        else if (score <= 2) activeColor = ContextCompat.getColor(this, R.color.amber);
        else activeColor = ContextCompat.getColor(this, R.color.mint);

        int idleColor = ContextCompat.getColor(this, R.color.line);
        for (int i = 0; i < strMods.length; i++) {
            strMods[i].setBackgroundColor(i < score ? activeColor : idleColor);
        }
    }

    private void attemptRegister() {
        if (isSubmitting) return;

        String fullName = textOf(etFullName);
        String email = textOf(etEmail);
        String mobile = textOf(etMobile);
        String password = textOf(etPassword);
        String confirm = textOf(etConfirmPassword);

        if (fullName.length() < 2) {
            etFullName.setError("Enter your full name");
            UiMotion.shake(qrCard);
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError("Enter a valid email address");
            UiMotion.shake(qrCard);
            return;
        }
        if (mobile.length() < 10) {
            etMobile.setError("Enter a valid mobile number");
            UiMotion.shake(qrCard);
            return;
        }
        if (password.length() < 8) {
            etPassword.setError("Password must be at least 8 characters");
            UiMotion.shake(qrCard);
            return;
        }
        if (!password.equals(confirm)) {
            etConfirmPassword.setError("Passwords do not match");
            UiMotion.shake(qrCard);
            return;
        }

        isSubmitting = true;
        btnRegister.setEnabled(false);
        qrCard.setState(QrFrameView.State.SCANNING);

        viewModel.register(fullName, email, mobile, password, confirm).observe(this, res -> {
            if (res.status == Resource.Status.LOADING) {
                progressBar.setVisibility(View.VISIBLE);
            } else if (res.status == Resource.Status.SUCCESS) {
                isSubmitting = false;
                btnRegister.setEnabled(true);
                progressBar.setVisibility(View.GONE);
                qrCard.setState(QrFrameView.State.SAFE);
                ToastHelper.show(this, ToastHelper.Type.SAFE, "Account created! Verify OTP.");
                Intent intent = new Intent(this, OtpVerificationActivity.class);
                intent.putExtra(OtpVerificationActivity.EXTRA_IDENTIFIER, email);
                intent.putExtra(OtpVerificationActivity.EXTRA_PURPOSE, "REGISTRATION");
                startActivity(intent);
                overridePendingTransition(R.anim.screen_enter, R.anim.screen_exit);
                finish();
            } else {
                isSubmitting = false;
                btnRegister.setEnabled(true);
                progressBar.setVisibility(View.GONE);
                qrCard.setState(QrFrameView.State.DANGER);
                UiMotion.shake(qrCard);
                ToastHelper.show(this, ToastHelper.Type.DANGER, res.message);
            }
        });
    }

    private String textOf(TextInputEditText field) {
        return field.getText() != null ? field.getText().toString().trim() : "";
    }
}
