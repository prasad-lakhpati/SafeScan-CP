package com.safescan.android.ui.auth;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.textfield.TextInputEditText;
import com.safescan.android.R;
import com.safescan.android.data.repository.Resource;
import com.safescan.android.ui.viewmodel.AuthViewModel;

public class ForgotPasswordActivity extends AppCompatActivity {

    private AuthViewModel viewModel;
    private TextInputEditText etIdentifier, etOtp, etNewPassword, etConfirmPassword;
    private ProgressBar progressBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot_password);

        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        etIdentifier = findViewById(R.id.etIdentifier);
        etOtp = findViewById(R.id.etOtp);
        etNewPassword = findViewById(R.id.etNewPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);
        progressBar = findViewById(R.id.progressBar);

        findViewById(R.id.btnSendResetOtp).setOnClickListener(v -> sendOtp());
        findViewById(R.id.btnResetPassword).setOnClickListener(v -> resetPassword());
    }

    private void sendOtp() {
        String id = textOf(etIdentifier);
        if (id.isEmpty()) {
            etIdentifier.setError("Enter email or mobile");
            return;
        }
        viewModel.forgotPassword(id).observe(this, res -> {
            if (res.status == Resource.Status.LOADING) {
                progressBar.setVisibility(View.VISIBLE);
            } else if (res.status == Resource.Status.SUCCESS) {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(this, "Reset OTP sent if account exists.", Toast.LENGTH_SHORT).show();
            } else {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(this, res.message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void resetPassword() {
        String id = textOf(etIdentifier);
        String otp = textOf(etOtp);
        String newPass = textOf(etNewPassword);
        String confirm = textOf(etConfirmPassword);

        if (id.isEmpty() || otp.length() != 6 || newPass.length() < 8 || !newPass.equals(confirm)) {
            Toast.makeText(this, "Enter valid identifier, 6-digit OTP, and matching 8+ char passwords", Toast.LENGTH_LONG).show();
            return;
        }

        viewModel.resetPassword(id, otp, newPass, confirm).observe(this, res -> {
            if (res.status == Resource.Status.LOADING) {
                progressBar.setVisibility(View.VISIBLE);
            } else if (res.status == Resource.Status.SUCCESS) {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(this, "Password reset successful. Log in now.", Toast.LENGTH_LONG).show();
                finish();
            } else {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(this, res.message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private String textOf(TextInputEditText field) {
        return field.getText() != null ? field.getText().toString().trim() : "";
    }
}
