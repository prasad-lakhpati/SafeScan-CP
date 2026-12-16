package com.safescan.android.data.repository;

import android.content.Context;
import android.os.Build;
import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.safescan.android.BuildConfig;

import com.safescan.android.data.model.ApiModels.*;
import com.safescan.android.data.remote.ApiClient;
import com.safescan.android.data.remote.SafeScanApiService;
import com.safescan.android.security.SecureTokenStorage;
import com.safescan.android.util.ApiErrorParser;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SafeScanRepository {

    private static final String TAG = "SafeScanNet";
    private final SafeScanApiService api;
    private final SecureTokenStorage tokenStorage;

    public SafeScanRepository(Context context) {
        ApiClient client = ApiClient.getInstance(context);
        this.api = client.getApiService();
        this.tokenStorage = client.getTokenStorage();
    }

    public SecureTokenStorage getTokenStorage() {
        return tokenStorage;
    }

    public LiveData<Resource<RegisterResponse>> register(RegisterRequest req) {
        return enqueue(api.register(req));
    }

    public LiveData<Resource<Void>> verifyOtp(VerifyOtpRequest req) {
        return enqueue(api.verifyOtp(req));
    }

    public LiveData<Resource<Void>> resendOtp(ResendOtpRequest req) {
        return enqueue(api.resendOtp(req));
    }

    public LiveData<Resource<AuthTokenResponse>> login(String identifier, String password) {
        MutableLiveData<Resource<AuthTokenResponse>> live = new MutableLiveData<>(Resource.loading());
        api.login(new LoginRequest(identifier, password, Build.MODEL)).enqueue(new Callback<ApiResponse<AuthTokenResponse>>() {
            @Override
            public void onResponse(Call<ApiResponse<AuthTokenResponse>> call, Response<ApiResponse<AuthTokenResponse>> response) {
                logResponse(call, response);
                if (response.isSuccessful() && response.body() != null && response.body().success && response.body().data != null) {
                    AuthTokenResponse data = response.body().data;
                    tokenStorage.saveTokens(data.accessToken, data.refreshToken);
                    if (data.user != null) {
                        tokenStorage.saveUserSummary(data.user.fullName, data.user.email);
                    }
                    live.postValue(Resource.success(data));
                } else {
                    String err = ApiErrorParser.parseError(response);
                    logErrorMessage(call, response.code(), err);
                    live.postValue(Resource.error(err));
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<AuthTokenResponse>> call, Throwable t) {
                logFailure(call, t);
                live.postValue(Resource.error(ApiErrorParser.parseFailure(t)));
            }
        });
        return live;
    }

    public LiveData<Resource<Void>> logout() {
        MutableLiveData<Resource<Void>> live = new MutableLiveData<>(Resource.loading());
        String refresh = tokenStorage.getRefreshToken();
        api.logout(new LogoutRequest(refresh)).enqueue(new Callback<ApiResponse<Void>>() {
            @Override
            public void onResponse(Call<ApiResponse<Void>> call, Response<ApiResponse<Void>> response) {
                tokenStorage.clearSession();
                live.postValue(Resource.success(null));
            }

            @Override
            public void onFailure(Call<ApiResponse<Void>> call, Throwable t) {
                tokenStorage.clearSession();
                live.postValue(Resource.success(null));
            }
        });
        return live;
    }

    public LiveData<Resource<Void>> forgotPassword(String identifier) {
        return enqueue(api.forgotPassword(new ForgotPasswordRequest(identifier)));
    }

    public LiveData<Resource<Void>> resetPassword(ResetPasswordRequest req) {
        return enqueue(api.resetPassword(req));
    }

    public LiveData<Resource<UserProfile>> getProfile() {
        return enqueue(api.getProfile());
    }

    public LiveData<Resource<UserProfile>> updateProfile(UpdateProfileRequest req) {
        return enqueue(api.updateProfile(req));
    }

    public LiveData<Resource<Void>> changePassword(ChangePasswordRequest req) {
        return enqueue(api.changePassword(req));
    }

    public LiveData<Resource<DashboardData>> getDashboard() {
        return enqueue(api.getDashboard());
    }

    public LiveData<Resource<PaymentDetails>> scanQr(String rawPayload, String qrSource) {
        return enqueue(api.scanQr(new QrScanRequest(rawPayload, qrSource)));
    }

    public LiveData<Resource<PageResponse<ScanHistoryItem>>> getScanHistory(int page, int size) {
        return enqueue(api.getScanHistory(page, size));
    }

    public LiveData<Resource<PaymentDetails>> getScanDetails(String scanId) {
        return enqueue(api.getScanDetails(scanId));
    }

    public LiveData<Resource<PageResponse<ReceiverProfile>>> searchReceivers(String query, int page, int size) {
        return enqueue(api.searchReceivers(query, page, size));
    }

    public LiveData<Resource<com.safescan.android.data.model.UnifiedSearchModels.UnifiedSearchResponse>> searchUnifiedReceivers(String query) {
        return enqueue(api.searchUnifiedReceivers(query));
    }

    public LiveData<Resource<ReceiverProfile>> getReceiver(String id) {
        return enqueue(api.getReceiver(id));
    }

    public LiveData<Resource<ReportedAccountItem>> saveReportedAccount(CreateReportedAccountRequest req) {
        return enqueue(api.saveReportedAccount(req));
    }

    public LiveData<Resource<PageResponse<ReportedAccountItem>>> getReportedAccounts(String query, int page, int size) {
        return enqueue(api.getReportedAccounts(query, page, size));
    }

    public LiveData<Resource<ReportedAccountItem>> updateReportedAccount(String id, UpdateReportedAccountRequest req) {
        return enqueue(api.updateReportedAccount(id, req));
    }

    public LiveData<Resource<Void>> deleteReportedAccount(String id) {
        return enqueue(api.deleteReportedAccount(id));
    }

    public LiveData<Resource<ReportResult>> submitReport(CreateReportRequest req) {
        return enqueue(api.submitReport(req));
    }

    public LiveData<Resource<PageResponse<NotificationItem>>> getNotifications(int page, int size) {
        return enqueue(api.getNotifications(page, size));
    }

    public LiveData<Resource<NotificationItem>> markNotificationRead(String id) {
        return enqueue(api.markNotificationRead(id));
    }

    public LiveData<Resource<PageResponse<UserActivityItem>>> getActivity(int page, int size) {
        return enqueue(api.getActivity(page, size));
    }

    private <T> LiveData<Resource<T>> enqueue(Call<ApiResponse<T>> call) {
        MutableLiveData<Resource<T>> live = new MutableLiveData<>(Resource.loading());
        call.enqueue(new Callback<ApiResponse<T>>() {
            @Override
            public void onResponse(Call<ApiResponse<T>> call, Response<ApiResponse<T>> response) {
                logResponse(call, response);
                if (response.isSuccessful() && response.body() != null && response.body().success) {
                    live.postValue(Resource.success(response.body().data));
                } else {
                    String err = ApiErrorParser.parseError(response);
                    logErrorMessage(call, response.code(), err);
                    live.postValue(Resource.error(err));
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<T>> call, Throwable t) {
                logFailure(call, t);
                live.postValue(Resource.error(ApiErrorParser.parseFailure(t)));
            }
        });
        return live;
    }

    private void logResponse(Call<?> call, Response<?> response) {
        if (BuildConfig.DEBUG) {
            Log.d(TAG, call.request().method() + " " + call.request().url() + " -> HTTP " + response.code());
        }
    }

    private void logErrorMessage(Call<?> call, int statusCode, String parsedError) {
        if (BuildConfig.DEBUG) {
            Log.w(TAG, call.request().method() + " " + call.request().url()
                    + " failed with HTTP " + statusCode + ": " + parsedError);
        }
    }

    private void logFailure(Call<?> call, Throwable t) {
        if (BuildConfig.DEBUG) {
            Log.e(TAG, call.request().method() + " " + call.request().url()
                    + " transport failure (" + t.getClass().getSimpleName() + "): " + t.getMessage(), t);
        }
    }
}
