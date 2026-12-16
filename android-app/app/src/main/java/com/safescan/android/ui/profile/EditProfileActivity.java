package com.safescan.android.ui.profile;

import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.safescan.android.R;
import com.safescan.android.data.model.ApiModels.ChangePasswordRequest;
import com.safescan.android.data.model.ApiModels.UpdateProfileRequest;
import com.safescan.android.data.model.ApiModels.UserProfile;
import com.safescan.android.data.repository.Resource;
import com.safescan.android.data.repository.SafeScanRepository;

public class EditProfileActivity extends AppCompatActivity {

    public static final String EXTRA_PROFILE = "extra_profile";

    private SafeScanRepository repository;
    private TextInputEditText etFullName, etMobile, etCurrentPassword, etNewPassword, etConfirmPassword;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_profile);

        repository = new SafeScanRepository(this);
        etFullName = findViewById(R.id.etFullName);
        etMobile = findViewById(R.id.etMobile);
        etCurrentPassword = findViewById(R.id.etCurrentPassword);
        etNewPassword = findViewById(R.id.etNewPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);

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
            Toast.makeText(this, "Enter valid name and mobile number", Toast.LENGTH_SHORT).show();
            return;
        }
        repository.updateProfile(new UpdateProfileRequest(name, mobile)).observe(this, res -> {
            if (res.status == Resource.Status.SUCCESS) {
                Toast.makeText(this, "Profile updated", Toast.LENGTH_SHORT).show();
                finish();
            } else if (res.status == Resource.Status.ERROR) {
                Toast.makeText(this, res.message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void changePassword() {
        String cur = textOf(etCurrentPassword);
        String nw = textOf(etNewPassword);
        String cnf = textOf(etConfirmPassword);
        if (cur.isEmpty() || nw.length() < 8 || !nw.equals(cnf)) {
            Toast.makeText(this, "Enter current password and matching 8+ char new password", Toast.LENGTH_LONG).show();
            return;
        }
        repository.changePassword(new ChangePasswordRequest(cur, nw, cnf)).observe(this, res -> {
            if (res.status == Resource.Status.SUCCESS) {
                Toast.makeText(this, "Password changed successfully", Toast.LENGTH_LONG).show();
                finish();
            } else if (res.status == Resource.Status.ERROR) {
                Toast.makeText(this, res.message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private String textOf(TextInputEditText field) {
        return field.getText() != null ? field.getText().toString().trim() : "";
    }
}
