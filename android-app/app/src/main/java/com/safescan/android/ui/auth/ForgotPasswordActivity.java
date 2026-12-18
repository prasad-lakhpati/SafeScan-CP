package com.safescan.android.ui.auth;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.textfield.TextInputEditText;
import com.safescan.android.R;
import com.safescan.android.data.repository.Resource;
import com.safescan.android.ui.viewmodel.AuthViewModel;
import com.safescan.android.ui.widget.ModuleLoaderView;
import com.safescan.android.ui.widget.QrFrameView;
import com.safescan.android.ui.widget.ToastHelper;
import com.safescan.android.util.UiMotion;

public class ForgotPasswordActivity extends AppCompatActivity {

    private AuthViewModel viewModel;
    private TextInputEditText etIdentifier, etOtp, etNewPassword, etConfirmPassword;
    private ModuleLoaderView progressBar;
    private QrFrameView qrCard;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot_password);
        UiMotion.applyEdgeToEdge(this, findViewById(R.id.forgotRoot));

        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        qrCard = findViewById(R.id.qrCard);
        etIdentifier = findViewById(R.id.etIdentifier);
        etOtp = findViewById(R.id.etOtp);
        etNewPassword = findViewById(R.id.etNewPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);
        progressBar = findViewById(R.id.progressBar);

        UiMotion.applyGradientText(findViewById(R.id.tvTitle), 0xFFF5F5F7, 0xFF9E9EA9);
        qrCard.playMount();

        findViewById(R.id.btnSendResetOtp).setOnClickListener(v -> sendOtp());
        findViewById(R.id.btnResetPassword).setOnClickListener(v -> resetPassword());
    }

    private void sendOtp() {
        String id = textOf(etIdentifier);
        if (id.isEmpty()) {
            etIdentifier.setError("Enter email or mobile");
            UiMotion.shake(qrCard);
            return;
        }
        qrCard.setState(QrFrameView.State.SCANNING);
        viewModel.forgotPassword(id).observe(this, res -> {
            if (res.status == Resource.Status.LOADING) {
                progressBar.setVisibility(View.VISIBLE);
            } else if (res.status == Resource.Status.SUCCESS) {
                progressBar.setVisibility(View.GONE);
                qrCard.setState(QrFrameView.State.SAFE);
                ToastHelper.show(this, ToastHelper.Type.SAFE, "Reset OTP sent if account exists.");
            } else {
                progressBar.setVisibility(View.GONE);
                qrCard.setState(QrFrameView.State.DANGER);
                UiMotion.shake(qrCard);
                ToastHelper.show(this, ToastHelper.Type.DANGER, res.message);
            }
        });
    }

    private void resetPassword() {
        String id = textOf(etIdentifier);
        String otp = textOf(etOtp);
        String newPass = textOf(etNewPassword);
        String confirm = textOf(etConfirmPassword);

        if (id.isEmpty() || otp.length() != 6 || newPass.length() < 8 || !newPass.equals(confirm)) {
            UiMotion.shake(qrCard);
            ToastHelper.show(this, ToastHelper.Type.WARN,
                    "Enter valid identifier, 6-digit OTP, and matching 8+ char passwords");
            return;
        }

        qrCard.setState(QrFrameView.State.SCANNING);
        viewModel.resetPassword(id, otp, newPass, confirm).observe(this, res -> {
            if (res.status == Resource.Status.LOADING) {
                progressBar.setVisibility(View.VISIBLE);
            } else if (res.status == Resource.Status.SUCCESS) {
                progressBar.setVisibility(View.GONE);
                qrCard.setState(QrFrameView.State.SAFE);
                ToastHelper.show(this, ToastHelper.Type.SAFE, "Password reset successful. Log in now.");
                finish();
            } else {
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
