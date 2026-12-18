package com.safescan.android.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.safescan.android.R;
import com.safescan.android.data.repository.Resource;
import com.safescan.android.ui.viewmodel.AuthViewModel;
import com.safescan.android.ui.widget.AuroraBackgroundView;
import com.safescan.android.ui.widget.ModuleLoaderView;
import com.safescan.android.ui.widget.QrFrameView;
import com.safescan.android.ui.widget.ToastHelper;
import com.safescan.android.util.UiMotion;

public class OtpVerificationActivity extends AppCompatActivity {

    public static final String EXTRA_IDENTIFIER = "extra_identifier";
    public static final String EXTRA_PURPOSE = "extra_purpose";

    private AuthViewModel viewModel;
    private TextInputEditText etOtp;
    private ModuleLoaderView progressBar;
    private QrFrameView qrCard;
    private AuroraBackgroundView auroraBg;
    private MaterialButton btnResendOtp;
    private QrFrameView[] otpFrames;
    private TextView[] otpDigits;
    private CountDownTimer resendTimer;

    private String identifier;
    private String purpose;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_otp_verification);
        UiMotion.applyEdgeToEdge(this, findViewById(R.id.otpRoot));

        identifier = getIntent().getStringExtra(EXTRA_IDENTIFIER);
        purpose = getIntent().getStringExtra(EXTRA_PURPOSE);
        if (purpose == null) purpose = "REGISTRATION";

        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        auroraBg = findViewById(R.id.auroraBg);
        qrCard = findViewById(R.id.qrCard);
        etOtp = findViewById(R.id.etOtp);
        progressBar = findViewById(R.id.progressBar);
        btnResendOtp = findViewById(R.id.btnResendOtp);
        TextView tvSubtitle = findViewById(R.id.tvSubtitle);
        if (identifier != null) {
            tvSubtitle.setText("Enter the 6-digit OTP sent for " + identifier);
        }

        UiMotion.applyGradientText(findViewById(R.id.tvTitle), 0xFFF5F5F7, 0xFF9E9EA9);
        qrCard.playMount();

        otpFrames = new QrFrameView[]{
                findViewById(R.id.otpFrame0), findViewById(R.id.otpFrame1),
                findViewById(R.id.otpFrame2), findViewById(R.id.otpFrame3),
                findViewById(R.id.otpFrame4), findViewById(R.id.otpFrame5)
        };
        otpDigits = new TextView[]{
                findViewById(R.id.otpDigit0), findViewById(R.id.otpDigit1),
                findViewById(R.id.otpDigit2), findViewById(R.id.otpDigit3),
                findViewById(R.id.otpDigit4), findViewById(R.id.otpDigit5)
        };

        findViewById(R.id.otpBoxesRow).setOnClickListener(v -> {
            etOtp.requestFocus();
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) imm.showSoftInput(etOtp, InputMethodManager.SHOW_IMPLICIT);
        });

        etOtp.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                syncOtpBoxes(s != null ? s.toString() : "");
            }
        });
        syncOtpBoxes("");

        findViewById(R.id.btnVerifyOtp).setOnClickListener(v -> verify());
        btnResendOtp.setOnClickListener(v -> resend());
    }

    private void syncOtpBoxes(String code) {
        for (int i = 0; i < 6; i++) {
            if (i < code.length()) {
                String ch = String.valueOf(code.charAt(i));
                if (!ch.equals(otpDigits[i].getText().toString())) {
                    otpDigits[i].setText(ch);
                    UiMotion.pulse(otpFrames[i]);
                }
                otpFrames[i].setState(QrFrameView.State.SCANNING);
            } else {
                otpDigits[i].setText("");
                otpFrames[i].setState(i == code.length() ? QrFrameView.State.SCANNING : QrFrameView.State.IDLE);
            }
        }
    }

    private void verify() {
        String otp = etOtp.getText() != null ? etOtp.getText().toString().trim() : "";
        if (otp.length() != 6) {
            etOtp.setError("Enter 6-digit OTP");
            UiMotion.shake(qrCard);
            return;
        }
        qrCard.setState(QrFrameView.State.SCANNING);
        viewModel.verifyOtp(identifier, otp, purpose).observe(this, res -> {
            if (res.status == Resource.Status.LOADING) {
                progressBar.setVisibility(View.VISIBLE);
            } else if (res.status == Resource.Status.SUCCESS) {
                progressBar.setVisibility(View.GONE);
                auroraBg.setTone(AuroraBackgroundView.Tone.SAFE);
                qrCard.setState(QrFrameView.State.SAFE);
                for (QrFrameView box : otpFrames) box.setState(QrFrameView.State.SAFE);
                ToastHelper.show(this, ToastHelper.Type.SAFE, "Account verified! Please log in.");
                Intent intent = new Intent(this, LoginActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                overridePendingTransition(R.anim.screen_enter, R.anim.screen_exit);
                finish();
            } else {
                progressBar.setVisibility(View.GONE);
                qrCard.setState(QrFrameView.State.DANGER);
                for (QrFrameView box : otpFrames) box.setState(QrFrameView.State.DANGER);
                UiMotion.shake(qrCard);
                ToastHelper.show(this, ToastHelper.Type.DANGER, res.message);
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
                ToastHelper.show(this, ToastHelper.Type.SAFE, "OTP resent");
                startResendCooldown();
            } else {
                progressBar.setVisibility(View.GONE);
                ToastHelper.show(this, ToastHelper.Type.DANGER, res.message);
            }
        });
    }

    private void startResendCooldown() {
        if (resendTimer != null) resendTimer.cancel();
        btnResendOtp.setEnabled(false);
        resendTimer = new CountDownTimer(30000, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                btnResendOtp.setText("Resend OTP (" + (millisUntilFinished / 1000) + "s)");
            }

            @Override
            public void onFinish() {
                btnResendOtp.setEnabled(true);
                btnResendOtp.setText("Resend OTP");
                UiMotion.pulse(btnResendOtp);
            }
        }.start();
    }

    @Override
    protected void onDestroy() {
        if (resendTimer != null) resendTimer.cancel();
        super.onDestroy();
    }
}
