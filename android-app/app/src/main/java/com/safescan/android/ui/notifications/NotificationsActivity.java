package com.safescan.android.ui.notifications;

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
import com.safescan.android.data.model.ApiModels.NotificationItem;
import com.safescan.android.data.repository.Resource;
import com.safescan.android.data.repository.SafeScanRepository;
import com.safescan.android.ui.widget.ModuleLoaderView;
import com.safescan.android.ui.widget.ToastHelper;
import com.safescan.android.util.RiskUiHelper;
import com.safescan.android.util.UiMotion;

import java.util.ArrayList;
import java.util.List;

public class NotificationsActivity extends AppCompatActivity {

    private SafeScanRepository repository;
    private ModuleLoaderView progressBar;
    private TextView tvEmptyState, tvListCount;
    private final List<NotificationItem> items = new ArrayList<>();
    private NotificationsAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_simple_list);
        UiMotion.applyEdgeToEdge(this, findViewById(R.id.simpleListRoot));

        repository = new SafeScanRepository(this);
        ((TextView) findViewById(R.id.tvListTitle)).setText("Notifications");
        tvListCount = findViewById(R.id.tvListCount);
        progressBar = findViewById(R.id.progressBar);
        tvEmptyState = findViewById(R.id.tvEmptyState);
        tvEmptyState.setText("No notifications yet.");

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        RecyclerView recycler = findViewById(R.id.recyclerList);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        adapter = new NotificationsAdapter();
        recycler.setAdapter(adapter);

        loadNotifications();
    }

    private void loadNotifications() {
        repository.getNotifications(0, 50).observe(this, res -> {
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

    private class NotificationsAdapter extends RecyclerView.Adapter<NotificationsAdapter.VH> {
        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_simple_row, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            NotificationItem item = items.get(position);
            holder.tvTitle.setText(item.title);
            holder.tvSubtitle.setText(item.message);
            RiskUiHelper.applyRiskBadge(NotificationsActivity.this, holder.tvBadge,
                    item.read ? "NOT_ASSESSED" : "SUSPICIOUS");
            holder.tvBadge.setText(item.read ? "READ" : "NEW");
            holder.itemView.setOnClickListener(v -> {
                if (!item.read) {
                    repository.markNotificationRead(item.id).observe(NotificationsActivity.this, res -> {
                        if (res.status == Resource.Status.SUCCESS) {
                            item.read = true;
                            notifyItemChanged(holder.getAdapterPosition());
                        }
                    });
                }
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
