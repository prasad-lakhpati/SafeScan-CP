package com.safescan.android.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.textfield.TextInputEditText;
import com.safescan.android.R;
import com.safescan.android.data.repository.Resource;
import com.safescan.android.ui.main.MainActivity;
import com.safescan.android.ui.viewmodel.AuthViewModel;

import java.util.Locale;

public class LoginActivity extends AppCompatActivity {

    private AuthViewModel viewModel;

    private TextInputEditText etIdentifier;
    private TextInputEditText etPassword;

    private Button btnLogin;
    private ProgressBar progressBar;

    private boolean isSubmitting = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        etIdentifier = findViewById(R.id.etIdentifier);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        progressBar = findViewById(R.id.progressBar);

        btnLogin.setOnClickListener(v -> attemptLogin());

        findViewById(R.id.btnGoRegister).setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));

        findViewById(R.id.tvForgotPassword).setOnClickListener(v ->
                startActivity(new Intent(this, ForgotPasswordActivity.class)));
    }

    private void attemptLogin() {

        if (isSubmitting) {
            return;
        }

        String identifier = textOf(etIdentifier);
        String password = textOf(etPassword);

        if (identifier.isEmpty()) {
            etIdentifier.setError("Email or mobile is required");
            etIdentifier.requestFocus();
            return;
        }

        if (password.isEmpty()) {
            etPassword.setError("Password is required");
            etPassword.requestFocus();
            return;
        }

        isSubmitting = true;
        setLoading(true);

        viewModel.login(identifier, password).observe(this, res -> {

            if (res == null) {
                resetLoading();
                Toast.makeText(
                        this,
                        "Something went wrong. Please try again.",
                        Toast.LENGTH_LONG
                ).show();
                return;
            }

            if (res.status == Resource.Status.LOADING) {
                setLoading(true);
                return;
            }

            resetLoading();

            if (res.status == Resource.Status.SUCCESS) {

                Intent intent = new Intent(this, MainActivity.class);

                intent.setFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK |
                                Intent.FLAG_ACTIVITY_CLEAR_TASK
                );

                startActivity(intent);
                finish();

            } else {

                String message = res.message != null
                        ? res.message
                        : "Login failed. Please try again.";

                String normalizedMessage = message.toLowerCase(Locale.ROOT);

                if (normalizedMessage.contains("verify your account")
                        || normalizedMessage.contains("account not verified")
                        || normalizedMessage.contains("not verified")) {

                    openOtpVerification(identifier);

                } else {

                    Toast.makeText(
                            this,
                            message,
                            Toast.LENGTH_LONG
                    ).show();
                }
            }
        });
    }

    private void openOtpVerification(String identifier) {

        Intent intent = new Intent(
                LoginActivity.this,
                OtpVerificationActivity.class
        );

        intent.putExtra(
                OtpVerificationActivity.EXTRA_IDENTIFIER,
                identifier
        );

        intent.putExtra(
                OtpVerificationActivity.EXTRA_PURPOSE,
                "REGISTRATION"
        );

        startActivity(intent);
    }

    private void setLoading(boolean loading) {

        progressBar.setVisibility(
                loading ? View.VISIBLE : View.GONE
        );

        btnLogin.setEnabled(!loading);
    }

    private void resetLoading() {

        isSubmitting = false;
        setLoading(false);
    }

    private String textOf(TextInputEditText field) {

        return field.getText() != null
                ? field.getText().toString().trim()
                : "";
    }
}
