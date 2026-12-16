package com.safescan.android.ui.main;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.safescan.android.R;
import com.safescan.android.ui.dashboard.DashboardFragment;
import com.safescan.android.ui.profile.ProfileFragment;
import com.safescan.android.ui.report.ReportedAccountsFragment;
import com.safescan.android.ui.scan.QrScannerActivity;

public class MainActivity extends AppCompatActivity {

    private BottomNavigationView bottomNav;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        bottomNav = findViewById(R.id.bottomNav);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_home) {
                switchFragment(new DashboardFragment());
                return true;
            } else if (id == R.id.nav_scan) {
                startActivity(new Intent(this, QrScannerActivity.class));
                return false;
            } else if (id == R.id.nav_reported) {
                switchFragment(new ReportedAccountsFragment());
                return true;
            } else if (id == R.id.nav_profile) {
                switchFragment(new ProfileFragment());
                return true;
            }
            return false;
        });

        if (savedInstanceState == null) {
            bottomNav.setSelectedItemId(R.id.nav_home);
        }
    }

    private void switchFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .setCustomAnimations(R.anim.screen_enter, R.anim.screen_exit)
                .replace(R.id.fragmentContainer, fragment)
                .commit();
    }
}
