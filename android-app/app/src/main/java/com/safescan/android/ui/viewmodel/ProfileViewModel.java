package com.safescan.android.ui.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.safescan.android.data.model.ApiModels.*;
import com.safescan.android.data.repository.Resource;
import com.safescan.android.data.repository.SafeScanRepository;

public class ProfileViewModel extends AndroidViewModel {

    private final SafeScanRepository repository;

    public ProfileViewModel(@NonNull Application application) {
        super(application);
        this.repository = new SafeScanRepository(application);
    }

    public LiveData<Resource<UserProfile>> loadProfile() {
        return repository.getProfile();
    }

    public LiveData<Resource<Void>> logout() {
        return repository.logout();
    }
}
