package com.safescan.android.ui.dashboard;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.safescan.android.R;
import com.safescan.android.data.model.ApiModels.DashboardData;
import com.safescan.android.data.model.ApiModels.NotificationItem;
import com.safescan.android.data.model.ApiModels.ScanHistoryItem;
import com.safescan.android.data.model.ApiModels.UserActivityItem;
import com.safescan.android.data.repository.Resource;
import com.safescan.android.ui.history.ActivityHistoryActivity;
import com.safescan.android.ui.history.ScanHistoryActivity;
import com.safescan.android.ui.notifications.NotificationsActivity;
import com.safescan.android.ui.report.ReportReceiverActivity;
import com.safescan.android.ui.scan.PaymentDetailsActivity;
import com.safescan.android.ui.scan.QrScannerActivity;
import com.safescan.android.ui.search.ManualSearchActivity;
import com.safescan.android.ui.viewmodel.DashboardViewModel;
import com.safescan.android.ui.widget.QrFrameView;
import com.safescan.android.ui.widget.ToastHelper;
import com.safescan.android.util.RiskUiHelper;
import com.safescan.android.util.UiMotion;

import java.util.List;

public class DashboardFragment extends Fragment {

    private static final String[] SAFETY_TIPS = {
            "You never need to scan a QR code or enter your UPI PIN to receive money.",
            "Always verify the receiver's registered name on SafeScan before confirming.",
            "Watch out for look-alike handles such as @okaxls or urgent refund requests.",
            "Pre-filled amount QRs from unknown sellers deserve extra verification."
    };

    private DashboardViewModel viewModel;
    private SwipeRefreshLayout swipeRefresh;
    private TextView tvGreeting, tvUnreadBadge, tvTotalScans, tvTotalReported, tvSuspiciousCount;
    private TextView tvProtectionStatus, tvSafetyTip;
    private View statusDot;
    private QrFrameView heroScanFrame;
    private LinearLayout containerRecentScans, containerAlerts, containerRecentActivity;

    private final Handler tipHandler = new Handler(Looper.getMainLooper());
    private int tipIndex = 0;
    private final Runnable rotateTipRunnable = new Runnable() {
        @Override
        public void run() {
            if (!isAdded() || tvSafetyTip == null) return;
            tipIndex = (tipIndex + 1) % SAFETY_TIPS.length;
            if (UiMotion.isReduced(requireContext())) {
                tvSafetyTip.setText(SAFETY_TIPS[tipIndex]);
            } else {
                tvSafetyTip.animate().alpha(0f).setDuration(180).withEndAction(() -> {
                    if (!isAdded()) return;
                    tvSafetyTip.setText(SAFETY_TIPS[tipIndex]);
                    tvSafetyTip.animate().alpha(1f).setDuration(240).start();
                }).start();
            }
            tipHandler.postDelayed(this, 8000);
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_dashboard, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(this).get(DashboardViewModel.class);
        swipeRefresh = view.findViewById(R.id.swipeRefresh);
        tvGreeting = view.findViewById(R.id.tvGreeting);
        tvUnreadBadge = view.findViewById(R.id.tvUnreadBadge);
        tvTotalScans = view.findViewById(R.id.tvTotalScans);
        tvTotalReported = view.findViewById(R.id.tvTotalReported);
        tvSuspiciousCount = view.findViewById(R.id.tvSuspiciousCount);
        tvProtectionStatus = view.findViewById(R.id.tvProtectionStatus);
        statusDot = view.findViewById(R.id.statusDot);
        tvSafetyTip = view.findViewById(R.id.tvSafetyTip);
        heroScanFrame = view.findViewById(R.id.heroScanFrame);
        containerRecentScans = view.findViewById(R.id.containerRecentScans);
        containerAlerts = view.findViewById(R.id.containerAlerts);
        containerRecentActivity = view.findViewById(R.id.containerRecentActivity);

        swipeRefresh.setColorSchemeColors(
                ContextCompat.getColor(requireContext(), R.color.cyan),
                ContextCompat.getColor(requireContext(), R.color.violet),
                ContextCompat.getColor(requireContext(), R.color.mint));
        swipeRefresh.setProgressBackgroundColorSchemeColor(
                ContextCompat.getColor(requireContext(), R.color.bg_2));

        heroScanFrame.playMount();
        UiMotion.pulse(statusDot);

        view.findViewById(R.id.btnScanQr).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), QrScannerActivity.class)));
        view.findViewById(R.id.btnManualSearch).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), ManualSearchActivity.class)));
        view.findViewById(R.id.cardReportReceiver).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), ReportReceiverActivity.class)));
        view.findViewById(R.id.btnNotifications).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), NotificationsActivity.class)));
        view.findViewById(R.id.tvViewAllScans).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), ScanHistoryActivity.class)));
        view.findViewById(R.id.tvViewAllActivity).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), ActivityHistoryActivity.class)));

        swipeRefresh.setOnRefreshListener(this::loadData);
        loadData();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadData();
        tipHandler.removeCallbacks(rotateTipRunnable);
        tipHandler.postDelayed(rotateTipRunnable, 8000);
    }

    @Override
    public void onPause() {
        tipHandler.removeCallbacks(rotateTipRunnable);
        super.onPause();
    }

    private void loadData() {
        viewModel.loadDashboard().observe(getViewLifecycleOwner(), res -> {
            if (res.status == Resource.Status.LOADING) {
                swipeRefresh.setRefreshing(true);
            } else if (res.status == Resource.Status.SUCCESS && res.data != null) {
                swipeRefresh.setRefreshing(false);
                bindDashboard(res.data);
            } else {
                swipeRefresh.setRefreshing(false);
                if (res.message != null) {
                    ToastHelper.show(requireContext(), ToastHelper.Type.DANGER, res.message);
                }
            }
        });
    }

    private void bindDashboard(DashboardData data) {
        tvGreeting.setText("Hi, " + (data.fullName != null ? data.fullName : "User"));
        UiMotion.animateCounter(tvTotalScans, data.totalScans);
        UiMotion.animateCounter(tvTotalReported, data.totalReportedAccounts);
        UiMotion.animateCounter(tvSuspiciousCount, data.suspiciousReceiversIdentified);

        if (data.suspiciousReceiversIdentified > 0) {
            int amber = ContextCompat.getColor(requireContext(), R.color.amber);
            tvProtectionStatus.setText("ACTIVE • " + data.suspiciousReceiversIdentified + " RISKY FLAGGED");
            tvProtectionStatus.setTextColor(amber);
            statusDot.setBackgroundTintList(android.content.res.ColorStateList.valueOf(amber));
        } else {
            int mint = ContextCompat.getColor(requireContext(), R.color.mint);
            tvProtectionStatus.setText("PROTECTED • READY");
            tvProtectionStatus.setTextColor(mint);
            statusDot.setBackgroundTintList(android.content.res.ColorStateList.valueOf(mint));
        }

        if (data.unreadNotifications > 0) {
            tvUnreadBadge.setVisibility(View.VISIBLE);
            tvUnreadBadge.setText(String.valueOf(data.unreadNotifications));
        } else {
            tvUnreadBadge.setVisibility(View.GONE);
        }

        renderRecentScans(data.recentScans);
        renderAlerts(data.securityAlerts);
        renderActivity(data.recentActivity);
    }

    private void renderRecentScans(List<ScanHistoryItem> scans) {
        containerRecentScans.removeAllViews();
        if (scans == null || scans.isEmpty()) {
            addEmptyHint(containerRecentScans, "No QR scans yet. Tap Scan QR Code to begin.");
            return;
        }
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        int limit = Math.min(scans.size(), 5);
        for (int i = 0; i < limit; i++) {
            ScanHistoryItem item = scans.get(i);
            View row = inflater.inflate(R.layout.item_simple_row, containerRecentScans, false);
            TextView tvTitle = row.findViewById(R.id.tvTitle);
            TextView tvSubtitle = row.findViewById(R.id.tvSubtitle);
            TextView tvBadge = row.findViewById(R.id.tvBadge);

            tvTitle.setText(item.receiverName != null ? item.receiverName : item.upiId);
            tvSubtitle.setText(item.upiId + (item.amount != null ? " • ₹" + item.amount : ""));
            RiskUiHelper.applyRiskBadge(requireContext(), tvBadge, item.assessmentStatus);
            row.setOnClickListener(v -> {
                Intent intent = new Intent(requireContext(), PaymentDetailsActivity.class);
                intent.putExtra(PaymentDetailsActivity.EXTRA_SCAN_ID, item.id);
                startActivity(intent);
            });
            containerRecentScans.addView(row);
            UiMotion.fadeInSlideUp(row, i * 40L);
        }
    }

    private void renderAlerts(List<NotificationItem> alerts) {
        containerAlerts.removeAllViews();
        if (alerts == null || alerts.isEmpty()) {
            addEmptyHint(containerAlerts, "No security alerts.");
            return;
        }
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (NotificationItem item : alerts) {
            View row = inflater.inflate(R.layout.item_simple_row, containerAlerts, false);
            TextView tvTitle = row.findViewById(R.id.tvTitle);
            TextView tvSubtitle = row.findViewById(R.id.tvSubtitle);
            TextView tvBadge = row.findViewById(R.id.tvBadge);
            tvTitle.setText(item.title);
            tvSubtitle.setText(item.message);
            RiskUiHelper.applyRiskBadge(requireContext(), tvBadge, item.read ? "NOT_ASSESSED" : "SUSPICIOUS");
            tvBadge.setText(item.read ? "READ" : "NEW");
            containerAlerts.addView(row);
        }
    }

    private void renderActivity(List<UserActivityItem> activities) {
        containerRecentActivity.removeAllViews();
        if (activities == null || activities.isEmpty()) {
            addEmptyHint(containerRecentActivity, "No recent activity.");
            return;
        }
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (UserActivityItem item : activities) {
            View row = inflater.inflate(R.layout.item_simple_row, containerRecentActivity, false);
            TextView tvTitle = row.findViewById(R.id.tvTitle);
            TextView tvSubtitle = row.findViewById(R.id.tvSubtitle);
            TextView tvBadge = row.findViewById(R.id.tvBadge);
            tvTitle.setText(item.activityType.replace('_', ' '));
            tvSubtitle.setText(item.description);
            tvBadge.setVisibility(View.GONE);
            containerRecentActivity.addView(row);
        }
    }

    private void addEmptyHint(LinearLayout parent, String text) {
        TextView tv = new TextView(requireContext());
        tv.setText(text);
        tv.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_low));
        tv.setPadding(4, 10, 4, 10);
        parent.addView(tv);
    }
}
