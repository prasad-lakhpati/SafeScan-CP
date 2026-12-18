package com.safescan.android.ui.scan;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.safescan.android.R;
import com.safescan.android.data.model.ApiModels.CreateReportedAccountRequest;
import com.safescan.android.data.model.ApiModels.PaymentDetails;
import com.safescan.android.data.model.ApiModels.ReceiverProfile;
import com.safescan.android.data.model.ApiModels.RiskAssessment;
import com.safescan.android.data.repository.Resource;
import com.safescan.android.data.repository.SafeScanRepository;
import com.safescan.android.ui.report.ReportReceiverActivity;
import com.safescan.android.ui.widget.AuroraBackgroundView;
import com.safescan.android.ui.widget.QrFrameView;
import com.safescan.android.ui.widget.SafetyScoreRingView;
import com.safescan.android.ui.widget.ToastHelper;
import com.safescan.android.util.RiskUiHelper;
import com.safescan.android.util.UiMotion;

import java.math.BigDecimal;

public class PaymentDetailsActivity extends AppCompatActivity {

    public static final String EXTRA_PAYMENT_DETAILS = "extra_payment_details";
    public static final String EXTRA_RECEIVER_PROFILE = "extra_receiver_profile";
    public static final String EXTRA_RECEIVER_ID = "extra_receiver_id";
    public static final String EXTRA_SCAN_ID = "extra_scan_id";

    private SafeScanRepository repository;
    private TextView tvReceiverName, tvUpiId, tvAmount, tvVerificationStatus;
    private TextView tvRiskStatus, tvRiskScore, tvReportCount, tvExplanation, tvAssessmentMeta, tvDisclaimer;
    private AuroraBackgroundView auroraBg;
    private QrFrameView receiverFrame;
    private SafetyScoreRingView safetyRing;

    private ReceiverProfile currentReceiver;
    private BigDecimal currentAmount;
    private String currentCurrency = "INR";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_payment_details);
        UiMotion.applyEdgeToEdge(this, findViewById(R.id.paymentDetailsRoot));

        repository = new SafeScanRepository(this);
        auroraBg = findViewById(R.id.auroraBg);
        receiverFrame = findViewById(R.id.receiverFrame);
        safetyRing = findViewById(R.id.safetyRing);

        tvReceiverName = findViewById(R.id.tvReceiverName);
        tvUpiId = findViewById(R.id.tvUpiId);
        tvAmount = findViewById(R.id.tvAmount);
        tvVerificationStatus = findViewById(R.id.tvVerificationStatus);
        tvRiskStatus = findViewById(R.id.tvRiskStatus);
        tvRiskScore = findViewById(R.id.tvRiskScore);
        tvReportCount = findViewById(R.id.tvReportCount);
        tvExplanation = findViewById(R.id.tvExplanation);
        tvAssessmentMeta = findViewById(R.id.tvAssessmentMeta);
        tvDisclaimer = findViewById(R.id.tvDisclaimer);

        receiverFrame.playMount();

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnReportReceiver).setOnClickListener(v -> openReportScreen());
        findViewById(R.id.btnSaveToList).setOnClickListener(v -> saveToPersonalList());
        findViewById(R.id.btnOpenUpiApp).setOnClickListener(v -> confirmUpiHandoff());
        findViewById(R.id.btnCopyUpi).setOnClickListener(v -> copyUpiId(v));

        PaymentDetails details = (PaymentDetails) getIntent().getSerializableExtra(EXTRA_PAYMENT_DETAILS);
        ReceiverProfile receiver = (ReceiverProfile) getIntent().getSerializableExtra(EXTRA_RECEIVER_PROFILE);
        String receiverId = getIntent().getStringExtra(EXTRA_RECEIVER_ID);
        String scanId = getIntent().getStringExtra(EXTRA_SCAN_ID);

        if (details != null) {
            bindPaymentDetails(details);
        } else if (receiver != null) {
            bindReceiver(receiver, null, "INR", null);
        } else if (scanId != null) {
            repository.getScanDetails(scanId).observe(this, res -> {
                if (res.status == Resource.Status.SUCCESS && res.data != null) {
                    bindPaymentDetails(res.data);
                } else if (res.status == Resource.Status.ERROR) {
                    ToastHelper.show(this, ToastHelper.Type.DANGER, res.message);
                }
            });
        } else if (receiverId != null) {
            repository.getReceiver(receiverId).observe(this, res -> {
                if (res.status == Resource.Status.SUCCESS && res.data != null) {
                    bindReceiver(res.data, null, "INR", null);
                } else if (res.status == Resource.Status.ERROR) {
                    ToastHelper.show(this, ToastHelper.Type.DANGER, res.message);
                }
            });
        }
    }

    private void copyUpiId(View v) {
        if (currentReceiver == null || currentReceiver.upiId == null) return;
        ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("UPI ID", currentReceiver.upiId));
            v.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
            UiMotion.pulse(v);
            ToastHelper.show(this, ToastHelper.Type.SAFE, "UPI ID copied");
        }
    }

    private void bindPaymentDetails(PaymentDetails details) {
        if (details.safetyDisclaimer != null) {
            tvDisclaimer.setText(details.safetyDisclaimer);
        }
        bindReceiver(details.receiver, details.amount, details.currency, details.scannedAt);
    }

    private void bindReceiver(ReceiverProfile receiver, BigDecimal amount, String currency, String timestamp) {
        if (receiver == null) return;
        this.currentReceiver = receiver;
        this.currentAmount = amount;
        this.currentCurrency = currency != null ? currency : "INR";

        tvReceiverName.setText(receiver.displayName != null && !receiver.displayName.isEmpty()
                ? receiver.displayName : "Unnamed Receiver");
        tvUpiId.setText(receiver.upiId);
        tvVerificationStatus.setText("Verification: " + (receiver.verificationStatus != null
                ? receiver.verificationStatus.replace('_', ' ') : "UNVERIFIED"));

        if (amount != null) {
            tvAmount.setVisibility(View.VISIBLE);
            tvAmount.setText("Amount: " + this.currentCurrency + " " + amount.toPlainString());
        } else {
            tvAmount.setVisibility(View.GONE);
        }

        tvReportCount.setText("Community Reports: " + receiver.totalReports);

        RiskAssessment ra = receiver.riskAssessment;
        String riskStatus = ra != null && ra.riskStatus != null ? ra.riskStatus : "NOT_ASSESSED";
        RiskUiHelper.applyRiskBadge(this, tvRiskStatus, riskStatus);
        RiskUiHelper.RiskStyle style = RiskUiHelper.styleFor(this, riskStatus);

        auroraBg.setTone(style.auroraTone);
        receiverFrame.setState(style.frameState);

        int endColor = style.mainColor;
        int startColor = style.frameState == QrFrameView.State.SAFE ? 0xFF9E9EA9 : style.mainColor;
        safetyRing.setStatusColors(startColor, endColor);

        if (ra != null && ra.riskScore != null) {
            tvRiskScore.setVisibility(View.VISIBLE);
            tvRiskScore.setText(ra.riskScore + "/100");
            safetyRing.animateTo(Math.max(0.12f, ra.riskScore.floatValue() / 100f));
        } else {
            tvRiskScore.setVisibility(View.GONE);
            safetyRing.animateTo(style.frameState == QrFrameView.State.SAFE ? 0.85f : 0.4f);
        }

        if (style.frameState == QrFrameView.State.DANGER) {
            UiMotion.shake(safetyRing);
        }

        tvExplanation.setText(ra != null && ra.explanation != null
                ? ra.explanation : "No risk assessment explanation available.");

        String source = ra != null && ra.assessmentSource != null ? ra.assessmentSource : "DEFAULT_FALLBACK";
        String assessedAt = ra != null && ra.assessedAt != null ? ra.assessedAt : (timestamp != null ? timestamp : "-");
        tvAssessmentMeta.setText("Source: " + source + " • Assessed: " + assessedAt);
    }

    private void openReportScreen() {
        if (currentReceiver == null) return;
        Intent intent = new Intent(this, ReportReceiverActivity.class);
        intent.putExtra(ReportReceiverActivity.EXTRA_UPI_ID, currentReceiver.upiId);
        intent.putExtra(ReportReceiverActivity.EXTRA_RECEIVER_NAME, currentReceiver.displayName);
        startActivity(intent);
        overridePendingTransition(R.anim.screen_enter, R.anim.screen_exit);
    }

    private void saveToPersonalList() {
        if (currentReceiver == null) return;
        repository.saveReportedAccount(new CreateReportedAccountRequest(
                currentReceiver.upiId, currentReceiver.displayName, currentReceiver.displayName, null))
                .observe(this, res -> {
                    if (res.status == Resource.Status.SUCCESS) {
                        ToastHelper.show(this, ToastHelper.Type.SAFE, "Saved to your personal reported accounts");
                    } else if (res.status == Resource.Status.ERROR) {
                        ToastHelper.show(this, ToastHelper.Type.DANGER, res.message);
                    }
                });
    }

    private void confirmUpiHandoff() {
        if (currentReceiver == null) return;
        new AlertDialog.Builder(this)
                .setTitle("Leave SafeScan?")
                .setMessage("SafeScan does not guarantee transaction safety. Only proceed to your UPI app if you trust " + currentReceiver.upiId + ".")
                .setPositiveButton("Open UPI App", (d, w) -> {
                    Uri.Builder builder = new Uri.Builder()
                            .scheme("upi")
                            .authority("pay")
                            .appendQueryParameter("pa", currentReceiver.upiId)
                            .appendQueryParameter("cu", currentCurrency);
                    if (currentReceiver.displayName != null) {
                        builder.appendQueryParameter("pn", currentReceiver.displayName);
                    }
                    if (currentAmount != null) {
                        builder.appendQueryParameter("am", currentAmount.toPlainString());
                    }
                    Intent upiIntent = new Intent(Intent.ACTION_VIEW, builder.build());
                    try {
                        startActivity(Intent.createChooser(upiIntent, "Choose UPI App"));
                    } catch (Exception e) {
                        ToastHelper.show(this, ToastHelper.Type.WARN, "No UPI app installed on this device");
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
