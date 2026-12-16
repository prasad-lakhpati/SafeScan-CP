package com.safescan.android.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.textfield.TextInputEditText;
import com.safescan.android.R;
import com.safescan.android.data.repository.Resource;
import com.safescan.android.ui.viewmodel.AuthViewModel;

public class RegisterActivity extends AppCompatActivity {

    private AuthViewModel viewModel;
    private TextInputEditText etFullName, etEmail, etMobile, etPassword, etConfirmPassword;
    private Button btnRegister;
    private ProgressBar progressBar;
    private boolean isSubmitting = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        etFullName = findViewById(R.id.etFullName);
        etEmail = findViewById(R.id.etEmail);
        etMobile = findViewById(R.id.etMobile);
        etPassword = findViewById(R.id.etPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);
        btnRegister = findViewById(R.id.btnRegister);
        progressBar = findViewById(R.id.progressBar);

        btnRegister.setOnClickListener(v -> attemptRegister());
        findViewById(R.id.tvBackToLogin).setOnClickListener(v -> finish());
    }

    private void attemptRegister() {
        if (isSubmitting) {
            return;
        }
        String fullName = textOf(etFullName);
        String email = textOf(etEmail);
        String mobile = textOf(etMobile);
        String password = textOf(etPassword);
        String confirm = textOf(etConfirmPassword);

        if (fullName.length() < 2) {
            etFullName.setError("Enter your full name");
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError("Enter a valid email address");
            return;
        }
        if (mobile.length() < 10) {
            etMobile.setError("Enter a valid mobile number");
            return;
        }
        if (password.length() < 8) {
            etPassword.setError("Password must be at least 8 characters");
            return;
        }
        if (!password.equals(confirm)) {
            etConfirmPassword.setError("Passwords do not match");
            return;
        }

        isSubmitting = true;
        btnRegister.setEnabled(false);
        viewModel.register(fullName, email, mobile, password, confirm).observe(this, res -> {
            if (res.status == Resource.Status.LOADING) {
                progressBar.setVisibility(View.VISIBLE);
            } else if (res.status == Resource.Status.SUCCESS) {
                isSubmitting = false;
                btnRegister.setEnabled(true);
                progressBar.setVisibility(View.GONE);
                Toast.makeText(this, "Account created! Verify OTP.", Toast.LENGTH_SHORT).show();
                Intent intent = new Intent(this, OtpVerificationActivity.class);
                intent.putExtra(OtpVerificationActivity.EXTRA_IDENTIFIER, email);
                intent.putExtra(OtpVerificationActivity.EXTRA_PURPOSE, "REGISTRATION");
                startActivity(intent);
                finish();
            } else {
                isSubmitting = false;
                btnRegister.setEnabled(true);
                progressBar.setVisibility(View.GONE);
                Toast.makeText(this, res.message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private String textOf(TextInputEditText field) {
        return field.getText() != null ? field.getText().toString().trim() : "";
    }
}
