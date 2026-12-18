package com.safescan.android.ui.profile;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.safescan.android.R;
import com.safescan.android.data.model.ApiModels.UserProfile;
import com.safescan.android.data.repository.Resource;
import com.safescan.android.ui.auth.LoginActivity;
import com.safescan.android.ui.history.ActivityHistoryActivity;
import com.safescan.android.ui.history.ScanHistoryActivity;
import com.safescan.android.ui.notifications.NotificationsActivity;
import com.safescan.android.ui.viewmodel.ProfileViewModel;
import com.safescan.android.ui.widget.QrFrameView;
import com.safescan.android.ui.widget.ToastHelper;
import com.safescan.android.util.UiMotion;

public class ProfileFragment extends Fragment {

    private ProfileViewModel viewModel;
    private TextView tvInitials, tvFullName, tvEmail, tvVerifiedBadge, tvMobile, tvCreatedAt;
    private QrFrameView profileFrame;
    private UserProfile currentProfile;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(this).get(ProfileViewModel.class);
        profileFrame = view.findViewById(R.id.profileFrame);
        tvInitials = view.findViewById(R.id.tvInitials);
        tvFullName = view.findViewById(R.id.tvFullName);
        tvEmail = view.findViewById(R.id.tvEmail);
        tvVerifiedBadge = view.findViewById(R.id.tvVerifiedBadge);
        tvMobile = view.findViewById(R.id.tvMobile);
        tvCreatedAt = view.findViewById(R.id.tvCreatedAt);

        profileFrame.playMount();

        view.findViewById(R.id.btnEditProfile).setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), EditProfileActivity.class);
            if (currentProfile != null) {
                intent.putExtra(EditProfileActivity.EXTRA_PROFILE, currentProfile);
            }
            startActivity(intent);
        });
        view.findViewById(R.id.btnScanHistory).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), ScanHistoryActivity.class)));
        view.findViewById(R.id.btnActivityHistory).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), ActivityHistoryActivity.class)));
        view.findViewById(R.id.btnNotifications).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), NotificationsActivity.class)));
        view.findViewById(R.id.btnToggleTheme).setOnClickListener(v ->
                UiMotion.toggleTheme(requireContext()));
        view.findViewById(R.id.btnLogout).setOnClickListener(v -> confirmLogout());
    }

    @Override
    public void onResume() {
        super.onResume();
        loadProfile();
    }

    private void loadProfile() {
        viewModel.loadProfile().observe(getViewLifecycleOwner(), res -> {
            if (res.status == Resource.Status.SUCCESS && res.data != null) {
                currentProfile = res.data;
                tvFullName.setText(res.data.fullName);
                tvEmail.setText(res.data.email);
                tvMobile.setText("Mobile: " + res.data.mobileNumber);
                tvCreatedAt.setText("Member since: " + (res.data.createdAt != null ? res.data.createdAt.substring(0, 10) : "-"));
                tvVerifiedBadge.setText(res.data.verified ? "VERIFIED ACCOUNT" : "UNVERIFIED");
                profileFrame.setState(res.data.verified ? QrFrameView.State.SAFE : QrFrameView.State.IDLE);
                if (res.data.fullName != null && !res.data.fullName.isEmpty()) {
                    tvInitials.setText(String.valueOf(res.data.fullName.charAt(0)).toUpperCase());
                }
            } else if (res.status == Resource.Status.ERROR) {
                ToastHelper.show(requireContext(), ToastHelper.Type.DANGER, res.message);
            }
        });
    }

    private void confirmLogout() {
        new AlertDialog.Builder(requireContext())
                .setTitle("Log Out")
                .setMessage("Are you sure you want to log out of SafeScan?")
                .setPositiveButton("Log Out", (d, w) -> viewModel.logout().observe(getViewLifecycleOwner(), res -> {
                    if (res.status != Resource.Status.LOADING) {
                        Intent intent = new Intent(requireContext(), LoginActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                        requireActivity().finish();
                    }
                }))
                .setNegativeButton("Cancel", null)
                .show();
    }
}
