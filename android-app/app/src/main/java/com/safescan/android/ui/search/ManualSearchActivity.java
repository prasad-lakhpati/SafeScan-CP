package com.safescan.android.ui.search;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.safescan.android.R;

public class ManualSearchActivity extends AppCompatActivity {

    private TextInputEditText etSearchQuery;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manual_search);

        etSearchQuery = findViewById(R.id.etSearchQuery);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnSearch).setOnClickListener(v -> {
            String query = etSearchQuery.getText() != null ? etSearchQuery.getText().toString().trim() : "";
            if (query.length() < 2) {
                etSearchQuery.setError("Enter at least 2 characters");
                return;
            }
            Intent intent = new Intent(this, SearchResultsActivity.class);
            intent.putExtra(SearchResultsActivity.EXTRA_QUERY, query);
            startActivity(intent);
        });
    }
}
