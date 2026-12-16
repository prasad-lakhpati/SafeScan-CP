package com.safescan.android.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.textfield.TextInputEditText;
import com.safescan.android.R;
import com.safescan.android.data.repository.Resource;
import com.safescan.android.ui.viewmodel.AuthViewModel;

public class OtpVerificationActivity extends AppCompatActivity {

    public static final String EXTRA_IDENTIFIER = "extra_identifier";
    public static final String EXTRA_PURPOSE = "extra_purpose";

    private AuthViewModel viewModel;
    private TextInputEditText etOtp;
    private ProgressBar progressBar;
    private String identifier;
    private String purpose;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_otp_verification);

        identifier = getIntent().getStringExtra(EXTRA_IDENTIFIER);
        purpose = getIntent().getStringExtra(EXTRA_PURPOSE);
        if (purpose == null) purpose = "REGISTRATION";

        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        etOtp = findViewById(R.id.etOtp);
        progressBar = findViewById(R.id.progressBar);
        TextView tvSubtitle = findViewById(R.id.tvSubtitle);
        if (identifier != null) {
            tvSubtitle.setText("Enter the 6-digit OTP sent for " + identifier);
        }

        findViewById(R.id.btnVerifyOtp).setOnClickListener(v -> verify());
        findViewById(R.id.btnResendOtp).setOnClickListener(v -> resend());
    }

    private void verify() {
        String otp = etOtp.getText() != null ? etOtp.getText().toString().trim() : "";
        if (otp.length() != 6) {
            etOtp.setError("Enter 6-digit OTP");
            return;
        }
        viewModel.verifyOtp(identifier, otp, purpose).observe(this, res -> {
            if (res.status == Resource.Status.LOADING) {
                progressBar.setVisibility(View.VISIBLE);
            } else if (res.status == Resource.Status.SUCCESS) {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(this, "Account verified! Please log in.", Toast.LENGTH_LONG).show();
                Intent intent = new Intent(this, LoginActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            } else {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(this, res.message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void resend() {
        if (identifier == null || identifier.isEmpty()) return;
        viewModel.resendOtp(identifier, purpose).observe(this, res -> {
            if (res.status == Resource.Status.LOADING) {
                progressBar.setVisibility(View.VISIBLE);
            } else if (res.status == Resource.Status.SUCCESS) {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(this, "OTP resent", Toast.LENGTH_SHORT).show();
            } else {
                progressBar.setVisibility(View.GONE);
                Toast.makeText(this, res.message, Toast.LENGTH_LONG).show();
            }
        });
    }
}
