package com.safescan.android.ui.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.safescan.android.data.model.ApiModels.*;
import com.safescan.android.data.repository.Resource;
import com.safescan.android.data.repository.SafeScanRepository;

public class AuthViewModel extends AndroidViewModel {

    private final SafeScanRepository repository;

    public AuthViewModel(@NonNull Application application) {
        super(application);
        this.repository = new SafeScanRepository(application);
    }

    public LiveData<Resource<RegisterResponse>> register(String fullName, String email, String mobile, String password, String confirm) {
        return repository.register(new RegisterRequest(fullName, email, mobile, password, confirm));
    }

    public LiveData<Resource<Void>> verifyOtp(String identifier, String otp, String purpose) {
        return repository.verifyOtp(new VerifyOtpRequest(identifier, otp, purpose));
    }

    public LiveData<Resource<Void>> resendOtp(String identifier, String purpose) {
        return repository.resendOtp(new ResendOtpRequest(identifier, purpose));
    }

    public LiveData<Resource<AuthTokenResponse>> login(String identifier, String password) {
        return repository.login(identifier, password);
    }

    public LiveData<Resource<Void>> forgotPassword(String identifier) {
        return repository.forgotPassword(identifier);
    }

    public LiveData<Resource<Void>> resetPassword(String identifier, String otp, String newPass, String confirmPass) {
        return repository.resetPassword(new ResetPasswordRequest(identifier, otp, newPass, confirmPass));
    }
}
