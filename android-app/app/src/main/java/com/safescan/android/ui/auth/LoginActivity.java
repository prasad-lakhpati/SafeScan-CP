package com.safescan.android.ui.auth;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.textfield.TextInputEditText;
import com.safescan.android.R;
import com.safescan.android.data.repository.Resource;
import com.safescan.android.ui.main.MainActivity;
import com.safescan.android.ui.viewmodel.AuthViewModel;
import com.safescan.android.ui.widget.AuroraBackgroundView;
import com.safescan.android.ui.widget.ModuleLoaderView;
import com.safescan.android.ui.widget.QrFrameView;
import com.safescan.android.ui.widget.ToastHelper;
import com.safescan.android.util.UiMotion;

import java.util.Locale;

public class LoginActivity extends AppCompatActivity {

    private AuthViewModel viewModel;

    private TextInputEditText etIdentifier;
    private TextInputEditText etPassword;
    private QrFrameView qrCard;
    private AuroraBackgroundView auroraBg;

    private Button btnLogin;
    private ModuleLoaderView progressBar;
    private ObjectAnimator logoFloatAnim;

    private boolean isSubmitting = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        UiMotion.applyEdgeToEdge(this, findViewById(R.id.loginRoot));

        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        auroraBg = findViewById(R.id.auroraBg);
        qrCard = findViewById(R.id.qrCard);
        etIdentifier = findViewById(R.id.etIdentifier);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        progressBar = findViewById(R.id.progressBar);

        TextView tvTitle = findViewById(R.id.tvTitle);
        UiMotion.applyGradientText(tvTitle, 0xFFF5F5F7, 0xFF9E9EA9);

        qrCard.playMount();
        View ivLogo = findViewById(R.id.ivLogo);
        if (!UiMotion.isReduced(this) && ivLogo != null) {
            float d = getResources().getDisplayMetrics().density;
            logoFloatAnim = ObjectAnimator.ofFloat(ivLogo, View.TRANSLATION_Y, -3f * d, 3f * d);
            logoFloatAnim.setDuration(4000);
            logoFloatAnim.setRepeatMode(ValueAnimator.REVERSE);
            logoFloatAnim.setRepeatCount(ValueAnimator.INFINITE);
            logoFloatAnim.setInterpolator(new LinearInterpolator());
            logoFloatAnim.start();
        }

        btnLogin.setOnClickListener(v -> attemptLogin());

        findViewById(R.id.btnGoRegister).setOnClickListener(v -> {
            startActivity(new Intent(this, RegisterActivity.class));
            overridePendingTransition(R.anim.screen_enter, R.anim.screen_exit);
        });

        findViewById(R.id.tvForgotPassword).setOnClickListener(v -> {
            startActivity(new Intent(this, ForgotPasswordActivity.class));
            overridePendingTransition(R.anim.screen_enter, R.anim.screen_exit);
        });
    }

    private void attemptLogin() {
        if (isSubmitting) return;

        String identifier = textOf(etIdentifier);
        String password = textOf(etPassword);

        if (identifier.isEmpty()) {
            etIdentifier.setError("Email or mobile is required");
            etIdentifier.requestFocus();
            UiMotion.shake(qrCard);
            return;
        }

        if (password.isEmpty()) {
            etPassword.setError("Password is required");
            etPassword.requestFocus();
            UiMotion.shake(qrCard);
            return;
        }

        isSubmitting = true;
        setLoading(true);
        qrCard.setState(QrFrameView.State.SCANNING);

        viewModel.login(identifier, password).observe(this, res -> {
            if (res == null) {
                resetLoading();
                qrCard.setState(QrFrameView.State.DANGER);
                UiMotion.shake(qrCard);
                ToastHelper.show(this, ToastHelper.Type.DANGER, "Something went wrong. Please try again.");
                return;
            }

            if (res.status == Resource.Status.LOADING) {
                setLoading(true);
                return;
            }

            resetLoading();

            if (res.status == Resource.Status.SUCCESS) {
                qrCard.setState(QrFrameView.State.SAFE);
                qrCard.snapTight();
                auroraBg.setTone(AuroraBackgroundView.Tone.SAFE);
                btnLogin.performHapticFeedback(HapticFeedbackConstants.CONFIRM);

                Intent intent = new Intent(this, MainActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                overridePendingTransition(R.anim.screen_enter, R.anim.screen_exit);
                finish();
            } else {
                String message = res.message != null ? res.message : "Login failed. Please try again.";
                String normalizedMessage = message.toLowerCase(Locale.ROOT);
                if (normalizedMessage.contains("verify your account")
                        || normalizedMessage.contains("account not verified")
                        || normalizedMessage.contains("not verified")) {
                    qrCard.setState(QrFrameView.State.WARN);
                    openOtpVerification(identifier);
                } else {
                    qrCard.setState(QrFrameView.State.DANGER);
                    UiMotion.shake(qrCard);
                    ToastHelper.show(this, ToastHelper.Type.DANGER, message);
                }
            }
        });
    }

    private void openOtpVerification(String identifier) {
        Intent intent = new Intent(LoginActivity.this, OtpVerificationActivity.class);
        intent.putExtra(OtpVerificationActivity.EXTRA_IDENTIFIER, identifier);
        intent.putExtra(OtpVerificationActivity.EXTRA_PURPOSE, "REGISTRATION");
        startActivity(intent);
        overridePendingTransition(R.anim.screen_enter, R.anim.screen_exit);
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnLogin.setEnabled(!loading);
        btnLogin.setAlpha(loading ? 0.6f : 1f);
    }

    private void resetLoading() {
        isSubmitting = false;
        setLoading(false);
    }

    private String textOf(TextInputEditText field) {
        return field.getText() != null ? field.getText().toString().trim() : "";
    }

    @Override
    protected void onDestroy() {
        if (logoFloatAnim != null) logoFloatAnim.cancel();
        super.onDestroy();
    }
}
