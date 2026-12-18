package com.safescan.android.ui.profile;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.safescan.android.R;
import com.safescan.android.data.model.ApiModels.ChangePasswordRequest;
import com.safescan.android.data.model.ApiModels.UpdateProfileRequest;
import com.safescan.android.data.model.ApiModels.UserProfile;
import com.safescan.android.data.repository.Resource;
import com.safescan.android.data.repository.SafeScanRepository;
import com.safescan.android.ui.widget.QrFrameView;
import com.safescan.android.ui.widget.ToastHelper;
import com.safescan.android.util.UiMotion;

public class EditProfileActivity extends AppCompatActivity {

    public static final String EXTRA_PROFILE = "extra_profile";

    private SafeScanRepository repository;
    private QrFrameView qrCard;
    private TextInputEditText etFullName, etMobile, etCurrentPassword, etNewPassword, etConfirmPassword;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_profile);
        UiMotion.applyEdgeToEdge(this, findViewById(R.id.editProfileRoot));

        repository = new SafeScanRepository(this);
        qrCard = findViewById(R.id.qrCard);
        etFullName = findViewById(R.id.etFullName);
        etMobile = findViewById(R.id.etMobile);
        etCurrentPassword = findViewById(R.id.etCurrentPassword);
        etNewPassword = findViewById(R.id.etNewPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);

        qrCard.playMount();

        UserProfile profile = (UserProfile) getIntent().getSerializableExtra(EXTRA_PROFILE);
        if (profile != null) {
            etFullName.setText(profile.fullName);
            etMobile.setText(profile.mobileNumber);
        }

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnSaveProfile).setOnClickListener(v -> saveProfile());
        findViewById(R.id.btnChangePassword).setOnClickListener(v -> changePassword());
    }

    private void saveProfile() {
        String name = textOf(etFullName);
        String mobile = textOf(etMobile);
        if (name.length() < 2 || mobile.length() < 10) {
            UiMotion.shake(qrCard);
            ToastHelper.show(this, ToastHelper.Type.WARN, "Enter valid name and mobile number");
            return;
        }
        repository.updateProfile(new UpdateProfileRequest(name, mobile)).observe(this, res -> {
            if (res.status == Resource.Status.SUCCESS) {
                ToastHelper.show(this, ToastHelper.Type.SAFE, "Profile updated");
                finish();
            } else if (res.status == Resource.Status.ERROR) {
                UiMotion.shake(qrCard);
                ToastHelper.show(this, ToastHelper.Type.DANGER, res.message);
            }
        });
    }

    private void changePassword() {
        String cur = textOf(etCurrentPassword);
        String nw = textOf(etNewPassword);
        String cnf = textOf(etConfirmPassword);
        if (cur.isEmpty() || nw.length() < 8 || !nw.equals(cnf)) {
            ToastHelper.show(this, ToastHelper.Type.WARN,
                    "Enter current password and matching 8+ char new password");
            return;
        }
        repository.changePassword(new ChangePasswordRequest(cur, nw, cnf)).observe(this, res -> {
            if (res.status == Resource.Status.SUCCESS) {
                ToastHelper.show(this, ToastHelper.Type.SAFE, "Password changed successfully");
                finish();
            } else if (res.status == Resource.Status.ERROR) {
                ToastHelper.show(this, ToastHelper.Type.DANGER, res.message);
            }
        });
    }

    private String textOf(TextInputEditText field) {
        return field.getText() != null ? field.getText().toString().trim() : "";
    }
}
