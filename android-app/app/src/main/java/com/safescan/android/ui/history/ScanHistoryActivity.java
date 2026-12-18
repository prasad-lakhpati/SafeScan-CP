package com.safescan.android.ui.history;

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
import com.safescan.android.data.model.ApiModels.ScanHistoryItem;
import com.safescan.android.data.repository.Resource;
import com.safescan.android.data.repository.SafeScanRepository;
import com.safescan.android.ui.scan.PaymentDetailsActivity;
import com.safescan.android.ui.widget.ModuleLoaderView;
import com.safescan.android.ui.widget.ToastHelper;
import com.safescan.android.util.RiskUiHelper;
import com.safescan.android.util.UiMotion;

import java.util.ArrayList;
import java.util.List;

public class ScanHistoryActivity extends AppCompatActivity {

    private ModuleLoaderView progressBar;
    private TextView tvEmptyState, tvListCount;
    private final List<ScanHistoryItem> items = new ArrayList<>();
    private ScanAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_simple_list);
        UiMotion.applyEdgeToEdge(this, findViewById(R.id.simpleListRoot));

        ((TextView) findViewById(R.id.tvListTitle)).setText("Scan History");
        tvListCount = findViewById(R.id.tvListCount);
        progressBar = findViewById(R.id.progressBar);
        tvEmptyState = findViewById(R.id.tvEmptyState);
        tvEmptyState.setText("No scan history yet.");

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        RecyclerView recycler = findViewById(R.id.recyclerList);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ScanAdapter();
        recycler.setAdapter(adapter);

        new SafeScanRepository(this).getScanHistory(0, 50).observe(this, res -> {
            if (res.status == Resource.Status.LOADING) {
                progressBar.setVisibility(View.VISIBLE);
            } else if (res.status == Resource.Status.SUCCESS && res.data != null) {
                progressBar.setVisibility(View.GONE);
                items.clear();
                if (res.data.items != null) items.addAll(res.data.items);
                adapter.notifyDataSetChanged();
                tvListCount.setVisibility(View.VISIBLE);
                tvListCount.setText(String.valueOf(items.size()));
                tvEmptyState.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
            } else {
                progressBar.setVisibility(View.GONE);
                ToastHelper.show(this, ToastHelper.Type.DANGER, res.message);
            }
        });
    }

    private class ScanAdapter extends RecyclerView.Adapter<ScanAdapter.VH> {
        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_simple_row, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            ScanHistoryItem item = items.get(position);
            holder.tvTitle.setText(item.receiverName != null && !item.receiverName.isEmpty() ? item.receiverName : item.upiId);
            holder.tvSubtitle.setText(item.upiId + (item.amount != null ? " • ₹" + item.amount : ""));
            RiskUiHelper.applyRiskBadge(ScanHistoryActivity.this, holder.tvBadge, item.assessmentStatus);
            holder.itemView.setOnClickListener(v -> {
                Intent intent = new Intent(ScanHistoryActivity.this, PaymentDetailsActivity.class);
                intent.putExtra(PaymentDetailsActivity.EXTRA_SCAN_ID, item.id);
                startActivity(intent);
                overridePendingTransition(R.anim.screen_enter, R.anim.screen_exit);
            });
        }

        @Override
        public int getItemCount() {
            return items.size();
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
