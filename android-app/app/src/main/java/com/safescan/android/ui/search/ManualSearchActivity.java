package com.safescan.android.ui.search;

import android.content.ClipboardManager;
import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.safescan.android.R;
import com.safescan.android.ui.widget.QrFrameView;
import com.safescan.android.ui.widget.ToastHelper;
import com.safescan.android.util.UiMotion;

public class ManualSearchActivity extends AppCompatActivity {

    private TextInputEditText etSearchQuery;
    private QrFrameView qrCard;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manual_search);
        UiMotion.applyEdgeToEdge(this, findViewById(R.id.manualSearchRoot));

        qrCard = findViewById(R.id.qrCard);
        etSearchQuery = findViewById(R.id.etSearchQuery);
        qrCard.playMount();

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnPaste).setOnClickListener(v -> {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null && cm.hasPrimaryClip() && cm.getPrimaryClip().getItemCount() > 0) {
                CharSequence text = cm.getPrimaryClip().getItemAt(0).getText();
                if (text != null) {
                    etSearchQuery.setText(text.toString().trim());
                    ToastHelper.show(this, ToastHelper.Type.INFO, "Pasted from clipboard");
                }
            }
        });
        findViewById(R.id.btnSearch).setOnClickListener(v -> {
            String query = etSearchQuery.getText() != null ? etSearchQuery.getText().toString().trim() : "";
            if (query.length() < 2) {
                etSearchQuery.setError("Enter at least 2 characters");
                UiMotion.shake(qrCard);
                return;
            }
            Intent intent = new Intent(this, SearchResultsActivity.class);
            intent.putExtra(SearchResultsActivity.EXTRA_QUERY, query);
            startActivity(intent);
            overridePendingTransition(R.anim.screen_enter, R.anim.screen_exit);
        });
    }
}
