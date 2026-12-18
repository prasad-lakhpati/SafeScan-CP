package com.safescan.android.ui.search;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.safescan.android.R;
import com.safescan.android.data.model.ApiModels.ReceiverProfile;
import com.safescan.android.data.model.UnifiedSearchModels.UnifiedSearchResultItem;
import com.safescan.android.data.repository.Resource;
import com.safescan.android.data.repository.SafeScanRepository;
import com.safescan.android.ml.LocalRiskAssessmentEngine;
import com.safescan.android.ui.scan.PaymentDetailsActivity;
import com.safescan.android.ui.widget.ModuleLoaderView;
import com.safescan.android.ui.widget.ToastHelper;
import com.safescan.android.util.RiskUiHelper;
import com.safescan.android.util.UiMotion;

import java.util.ArrayList;
import java.util.List;

public class SearchResultsActivity extends AppCompatActivity {

    public static final String EXTRA_QUERY = "extra_query";

    private ModuleLoaderView progressBar;
    private TextView tvEmptyState;
    private final List<UnifiedSearchResultItem> results = new ArrayList<>();
    private ResultsAdapter adapter;
    private LocalRiskAssessmentEngine mlEngine;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_search_results);
        UiMotion.applyEdgeToEdge(this, findViewById(R.id.searchResultsRoot));

        mlEngine = new LocalRiskAssessmentEngine(this);

        String query = getIntent().getStringExtra(EXTRA_QUERY);
        progressBar = findViewById(R.id.progressBar);
        tvEmptyState = findViewById(R.id.tvEmptyState);
        TextView tvHeader = findViewById(R.id.tvResultsHeader);
        tvHeader.setText("Results for \"" + query + "\"");

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        RecyclerView recycler = findViewById(R.id.recyclerResults);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ResultsAdapter();
        recycler.setAdapter(adapter);

        SafeScanRepository repository = new SafeScanRepository(this);
        repository.searchUnifiedReceivers(query).observe(this, res -> {
            if (res.status == Resource.Status.LOADING) {
                progressBar.setVisibility(View.VISIBLE);
            } else if (res.status == Resource.Status.SUCCESS && res.data != null) {
                progressBar.setVisibility(View.GONE);
                results.clear();
                if (res.data.results != null) {
                    for (UnifiedSearchResultItem item : res.data.results) {
                        if (item.riskLevel == null || "NOT_ASSESSED".equals(item.riskLevel) || "UNKNOWN".equals(item.riskLevel)) {
                            ReceiverProfile tempProfile = new ReceiverProfile();
                            tempProfile.upiId = item.upiId;
                            tempProfile.totalReports = (int) item.reportCount;
                            item.riskLevel = mlEngine.evaluateRisk(tempProfile).riskStatus;
                        }
                        results.add(item);
                    }
                }
                adapter.notifyDataSetChanged();
                recycler.scheduleLayoutAnimation();
                tvEmptyState.setVisibility(results.isEmpty() ? View.VISIBLE : View.GONE);
            } else {
                progressBar.setVisibility(View.GONE);
                ToastHelper.show(this, ToastHelper.Type.DANGER, res.message);
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (mlEngine != null) {
            mlEngine.close();
        }
    }

    private class ResultsAdapter extends RecyclerView.Adapter<ResultsAdapter.VH> {
        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_simple_row, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            UnifiedSearchResultItem item = results.get(position);
            String displayTitle = item.receiverName != null && !item.receiverName.isEmpty() ? item.receiverName : item.upiId;
            holder.tvTitle.setText(displayTitle);

            String subtitle = item.upiId + " • " + item.reportCount + " reports";
            if (item.phoneNumber != null && !item.phoneNumber.isEmpty()) {
                subtitle += " • " + item.phoneNumber;
            }
            holder.tvSubtitle.setText(subtitle);

            RiskUiHelper.applyRiskBadge(SearchResultsActivity.this, holder.tvBadge, item.riskLevel);

            holder.itemView.setOnClickListener(v -> {
                Intent intent = new Intent(SearchResultsActivity.this, PaymentDetailsActivity.class);
                ReceiverProfile rp = new ReceiverProfile();
                rp.id = item.sourceRecordId;
                rp.upiId = item.upiId;
                rp.displayName = item.receiverName;
                rp.totalReports = (int) item.reportCount;
                rp.verificationStatus = item.status;

                intent.putExtra(PaymentDetailsActivity.EXTRA_RECEIVER_PROFILE, rp);
                intent.putExtra("extra_source", item.source);
                startActivity(intent);
                overridePendingTransition(R.anim.screen_enter, R.anim.screen_exit);
            });
        }

        @Override
        public int getItemCount() {
            return results.size();
        }

        class VH extends RecyclerView.ViewHolder {
            final TextView tvTitle, tvSubtitle, tvBadge;

            VH(@NonNull View itemView) {
                super(itemView);
                tvTitle = itemView.findViewById(R.id.tvTitle);
                tvSubtitle = itemView.findViewById(R.id.tvSubtitle);
                tvBadge = itemView.findViewById(R.id.tvBadge);
            }
        }
    }
}
