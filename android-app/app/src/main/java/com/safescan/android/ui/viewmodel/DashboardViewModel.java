package com.safescan.android.ui.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.safescan.android.data.model.ApiModels.DashboardData;
import com.safescan.android.data.repository.Resource;
import com.safescan.android.data.repository.SafeScanRepository;

public class DashboardViewModel extends AndroidViewModel {

    private final SafeScanRepository repository;

    public DashboardViewModel(@NonNull Application application) {
        super(application);
        this.repository = new SafeScanRepository(application);
    }

    public LiveData<Resource<DashboardData>> loadDashboard() {
        return repository.getDashboard();
    }
}
