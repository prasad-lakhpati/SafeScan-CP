package com.safescan.android.ui.report;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.safescan.android.R;
import com.safescan.android.data.model.ApiModels.ReportedAccountItem;
import com.safescan.android.util.RiskUiHelper;

import java.util.ArrayList;
import java.util.List;

public class ReportedAccountsAdapter extends RecyclerView.Adapter<ReportedAccountsAdapter.ViewHolder> {

    public interface Listener {
        void onEdit(ReportedAccountItem item);
        void onDelete(ReportedAccountItem item);
        void onOpenDetails(ReportedAccountItem item);
    }

    private final List<ReportedAccountItem> items = new ArrayList<>();
    private final Listener listener;

    public ReportedAccountsAdapter(Listener listener) {
        this.listener = listener;
    }

    public void setItems(List<ReportedAccountItem> newItems) {
        items.clear();
        if (newItems != null) items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_reported_account, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ReportedAccountItem item = items.get(position);
        Context ctx = holder.itemView.getContext();

        String title = item.nickname != null && !item.nickname.isEmpty()
                ? item.nickname
                : (item.receiverName != null && !item.receiverName.isEmpty() ? item.receiverName : item.upiId);
        holder.tvNickname.setText(title);
        holder.tvUpiId.setText(item.upiId + " • " + item.totalReports + " reports");
        holder.tvNotes.setText(item.notes != null && !item.notes.isEmpty() ? item.notes : "No personal notes");
        RiskUiHelper.applyRiskBadge(ctx, holder.tvRiskBadge, item.riskStatus);
        holder.accentBar.setBackgroundColor(RiskUiHelper.styleFor(ctx, item.riskStatus).mainColor);

        holder.itemView.setOnClickListener(v -> listener.onOpenDetails(item));
        holder.btnEdit.setOnClickListener(v -> listener.onEdit(item));
        holder.btnDelete.setOnClickListener(v -> listener.onDelete(item));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final View accentBar;
        final TextView tvNickname, tvUpiId, tvNotes, tvRiskBadge, btnEdit, btnDelete;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            accentBar = itemView.findViewById(R.id.accentBar);
            tvNickname = itemView.findViewById(R.id.tvNickname);
            tvUpiId = itemView.findViewById(R.id.tvUpiId);
            tvNotes = itemView.findViewById(R.id.tvNotes);
            tvRiskBadge = itemView.findViewById(R.id.tvRiskBadge);
            btnEdit = itemView.findViewById(R.id.btnEdit);
            btnDelete = itemView.findViewById(R.id.btnDelete);
        }
    }
}
