package com.safescan.android.ui.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.safescan.android.data.model.ApiModels.*;
import com.safescan.android.data.repository.Resource;
import com.safescan.android.data.repository.SafeScanRepository;

public class ReportedAccountsViewModel extends AndroidViewModel {

    private final SafeScanRepository repository;

    public ReportedAccountsViewModel(@NonNull Application application) {
        super(application);
        this.repository = new SafeScanRepository(application);
    }

    public LiveData<Resource<PageResponse<ReportedAccountItem>>> loadAccounts(String query) {
        return repository.getReportedAccounts(query, 0, 50);
    }

    public LiveData<Resource<Void>> deleteAccount(String id) {
        return repository.deleteReportedAccount(id);
    }
}
