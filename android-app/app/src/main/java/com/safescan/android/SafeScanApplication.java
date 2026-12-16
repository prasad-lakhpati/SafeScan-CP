package com.safescan.android;

import android.app.Application;

import com.safescan.android.data.remote.ApiClient;
import com.safescan.android.util.UiMotion;

public class SafeScanApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        UiMotion.applySavedTheme(this);
        ApiClient.getInstance(this);
    }
}
