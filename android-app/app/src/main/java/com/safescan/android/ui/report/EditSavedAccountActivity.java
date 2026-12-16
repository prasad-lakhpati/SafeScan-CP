package com.safescan.android.ui.report;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.safescan.android.R;
import com.safescan.android.data.model.ApiModels.ReportedAccountItem;
import com.safescan.android.data.model.ApiModels.UpdateReportedAccountRequest;
import com.safescan.android.data.repository.Resource;
import com.safescan.android.data.repository.SafeScanRepository;

public class EditSavedAccountActivity extends AppCompatActivity {

    public static final String EXTRA_ACCOUNT = "extra_account";

    private TextInputEditText etNickname, etNotes;
    private ProgressBar progressBar;
    private ReportedAccountItem account;
    private SafeScanRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_saved_account);

        account = (ReportedAccountItem) getIntent().getSerializableExtra(EXTRA_ACCOUNT);
        if (account == null) {
            finish();
            return;
        }

        repository = new SafeScanRepository(this);
        TextView tvUpiId = findViewById(R.id.tvUpiId);
        etNickname = findViewById(R.id.etNickname);
        etNotes = findViewById(R.id.etNotes);
        progressBar = findViewById(R.id.progressBar);

        tvUpiId.setText(account.upiId);
        etNickname.setText(account.nickname);
        etNotes.setText(account.notes);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnSave).setOnClickListener(v -> save());
    }

    private void save() {
        String nickname = etNickname.getText() != null ? etNickname.getText().toString().trim() : "";
        String notes = etNotes.getText() != null ? etNotes.getText().toString().trim() : "";

        repository.updateReportedAccount(account.id, new UpdateReportedAccountRequest(nickname, notes))
                .observe(this, res -> {
                    if (res.status == Resource.Status.LOADING) {
                        progressBar.setVisibility(View.VISIBLE);
                    } else if (res.status == Resource.Status.SUCCESS) {
                        progressBar.setVisibility(View.GONE);
                        Toast.makeText(this, "Saved account updated", Toast.LENGTH_SHORT).show();
                        finish();
                    } else {
                        progressBar.setVisibility(View.GONE);
                        Toast.makeText(this, res.message, Toast.LENGTH_SHORT).show();
                    }
                });
    }
}
