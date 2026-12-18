package com.safescan.android.ui.report;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.Spinner;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.safescan.android.R;
import com.safescan.android.data.model.ApiModels.CreateReportRequest;
import com.safescan.android.data.repository.Resource;
import com.safescan.android.data.repository.SafeScanRepository;
import com.safescan.android.ui.widget.ModuleLoaderView;
import com.safescan.android.ui.widget.QrFrameView;
import com.safescan.android.ui.widget.ToastHelper;
import com.safescan.android.util.UiMotion;
import com.safescan.android.util.UpiQrParser;

import java.math.BigDecimal;

public class ReportReceiverActivity extends AppCompatActivity {

    public static final String EXTRA_UPI_ID = "extra_upi_id";
    public static final String EXTRA_RECEIVER_NAME = "extra_receiver_name";

    private static final String[] CATEGORIES = {
            "PAYMENT_FRAUD",
            "FAKE_MERCHANT",
            "IMPERSONATION",
            "SCAM",
            "SUSPICIOUS_ACTIVITY",
            "OTHER"
    };

    private TextInputEditText etUpiId, etReceiverName, etDescription, etAmount, etEvidence, etNickname;
    private Spinner spinnerCategory;
    private CheckBox cbSavePersonal;
    private ModuleLoaderView progressBar;
    private QrFrameView qrCard;
    private SafeScanRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_report_receiver);
        UiMotion.applyEdgeToEdge(this, findViewById(R.id.reportReceiverRoot));

        repository = new SafeScanRepository(this);
        qrCard = findViewById(R.id.qrCard);
        etUpiId = findViewById(R.id.etUpiId);
        etReceiverName = findViewById(R.id.etReceiverName);
        etDescription = findViewById(R.id.etDescription);
        etAmount = findViewById(R.id.etAmount);
        etEvidence = findViewById(R.id.etEvidence);
        etNickname = findViewById(R.id.etNickname);
        spinnerCategory = findViewById(R.id.spinnerCategory);
        cbSavePersonal = findViewById(R.id.cbSavePersonal);
        progressBar = findViewById(R.id.progressBar);

        qrCard.playMount();

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_dropdown_item, CATEGORIES);
        spinnerCategory.setAdapter(adapter);

        String prefillUpi = getIntent().getStringExtra(EXTRA_UPI_ID);
        String prefillName = getIntent().getStringExtra(EXTRA_RECEIVER_NAME);
        if (prefillUpi != null) etUpiId.setText(prefillUpi);
        if (prefillName != null) etReceiverName.setText(prefillName);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnSubmitReport).setOnClickListener(v -> submit());
    }

    private void submit() {
        String upiId = textOf(etUpiId);
        String desc = textOf(etDescription);

        if (!UpiQrParser.isValidUpiId(upiId)) {
            etUpiId.setError("Enter a valid UPI ID (e.g. name@bank)");
            UiMotion.shake(qrCard);
            return;
        }
        if (desc.length() < 10) {
            etDescription.setError("Please describe the incident (min 10 chars)");
            UiMotion.shake(qrCard);
            return;
        }

        CreateReportRequest req = new CreateReportRequest();
        req.upiId = upiId;
        req.receiverName = textOf(etReceiverName);
        req.reportCategory = CATEGORIES[spinnerCategory.getSelectedItemPosition()];
        req.description = desc;
        String amtStr = textOf(etAmount);
        if (!amtStr.isEmpty()) {
            try {
                req.amountInvolved = new BigDecimal(amtStr);
            } catch (NumberFormatException e) {
                etAmount.setError("Invalid amount");
                UiMotion.shake(qrCard);
                return;
            }
        }
        req.evidenceReference = textOf(etEvidence);
        req.saveToPersonalList = cbSavePersonal.isChecked();
        req.personalNickname = textOf(etNickname);

        repository.submitReport(req).observe(this, res -> {
            if (res.status == Resource.Status.LOADING) {
                progressBar.setVisibility(View.VISIBLE);
            } else if (res.status == Resource.Status.SUCCESS) {
                progressBar.setVisibility(View.GONE);
                qrCard.setState(QrFrameView.State.SAFE);
                ToastHelper.show(this, ToastHelper.Type.SAFE, "Report submitted successfully");
                finish();
            } else {
                progressBar.setVisibility(View.GONE);
                UiMotion.shake(qrCard);
                ToastHelper.show(this, ToastHelper.Type.DANGER, res.message);
            }
        });
    }

    private String textOf(TextInputEditText field) {
        return field.getText() != null ? field.getText().toString().trim() : "";
    }
}
