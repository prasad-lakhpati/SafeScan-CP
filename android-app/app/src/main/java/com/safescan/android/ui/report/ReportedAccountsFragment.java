package com.safescan.android.ui.report;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.textfield.TextInputEditText;
import com.safescan.android.R;
import com.safescan.android.data.model.ApiModels.ReportedAccountItem;
import com.safescan.android.data.repository.Resource;
import com.safescan.android.ui.scan.PaymentDetailsActivity;
import com.safescan.android.ui.viewmodel.ReportedAccountsViewModel;
import com.safescan.android.ui.widget.ModuleLoaderView;
import com.safescan.android.ui.widget.ToastHelper;

public class ReportedAccountsFragment extends Fragment implements ReportedAccountsAdapter.Listener {

    private ReportedAccountsViewModel viewModel;
    private ReportedAccountsAdapter adapter;
    private ModuleLoaderView progressBar;
    private TextView tvEmptyState, tvCountBadge;
    private TextInputEditText etSearchSaved;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_reported_accounts, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(this).get(ReportedAccountsViewModel.class);
        progressBar = view.findViewById(R.id.progressBar);
        tvEmptyState = view.findViewById(R.id.tvEmptyState);
        tvCountBadge = view.findViewById(R.id.tvCountBadge);
        etSearchSaved = view.findViewById(R.id.etSearchSaved);

        RecyclerView recycler = view.findViewById(R.id.recyclerReported);
        recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new ReportedAccountsAdapter(this);
        recycler.setAdapter(adapter);

        view.findViewById(R.id.btnAddReport).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), ReportReceiverActivity.class)));

        etSearchSaved.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                loadAccounts(s.toString().trim());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        loadAccounts(null);
    }

    @Override
    public void onResume() {
        super.onResume();
        String q = etSearchSaved.getText() != null ? etSearchSaved.getText().toString().trim() : null;
        loadAccounts(q);
    }

    private void loadAccounts(String query) {
        viewModel.loadAccounts(query).observe(getViewLifecycleOwner(), res -> {
            if (res.status == Resource.Status.LOADING) {
                progressBar.setVisibility(View.VISIBLE);
            } else if (res.status == Resource.Status.SUCCESS && res.data != null) {
                progressBar.setVisibility(View.GONE);
                adapter.setItems(res.data.items);
                int count = res.data.items != null ? res.data.items.size() : 0;
                tvCountBadge.setText(String.valueOf(count));
                tvEmptyState.setVisibility(count == 0 ? View.VISIBLE : View.GONE);
            } else {
                progressBar.setVisibility(View.GONE);
                ToastHelper.show(requireContext(), ToastHelper.Type.DANGER, res.message);
            }
        });
    }

    @Override
    public void onEdit(ReportedAccountItem item) {
        Intent intent = new Intent(requireContext(), EditSavedAccountActivity.class);
        intent.putExtra(EditSavedAccountActivity.EXTRA_ACCOUNT, item);
        startActivity(intent);
    }

    @Override
    public void onDelete(ReportedAccountItem item) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Remove Saved Account")
                .setMessage("Remove " + item.upiId + " from your personal list? Global reports are not affected.")
                .setPositiveButton("Remove", (d, w) -> {
                    viewModel.deleteAccount(item.id).observe(getViewLifecycleOwner(), res -> {
                        if (res.status == Resource.Status.SUCCESS) {
                            ToastHelper.show(requireContext(), ToastHelper.Type.SAFE, "Removed from personal list");
                            loadAccounts(etSearchSaved.getText() != null ? etSearchSaved.getText().toString().trim() : null);
                        } else if (res.status == Resource.Status.ERROR) {
                            ToastHelper.show(requireContext(), ToastHelper.Type.DANGER, res.message);
                        }
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    public void onOpenDetails(ReportedAccountItem item) {
        Intent intent = new Intent(requireContext(), PaymentDetailsActivity.class);
        intent.putExtra(PaymentDetailsActivity.EXTRA_RECEIVER_ID, item.receiverId);
        startActivity(intent);
    }
}
