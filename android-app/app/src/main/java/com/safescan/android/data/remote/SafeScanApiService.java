package com.safescan.android.data.remote;

import com.safescan.android.data.model.ApiModels.*;

import retrofit2.Call;
import retrofit2.http.*;

public interface SafeScanApiService {

    @POST("auth/register")
    Call<ApiResponse<RegisterResponse>> register(@Body RegisterRequest request);

    @POST("auth/verify-otp")
    Call<ApiResponse<Void>> verifyOtp(@Body VerifyOtpRequest request);

    @POST("auth/resend-otp")
    Call<ApiResponse<Void>> resendOtp(@Body ResendOtpRequest request);

    @POST("auth/login")
    Call<ApiResponse<AuthTokenResponse>> login(@Body LoginRequest request);

    @POST("auth/refresh")
    Call<ApiResponse<AuthTokenResponse>> refresh(@Body RefreshTokenRequest request);

    @POST("auth/logout")
    Call<ApiResponse<Void>> logout(@Body LogoutRequest request);

    @POST("auth/forgot-password")
    Call<ApiResponse<Void>> forgotPassword(@Body ForgotPasswordRequest request);

    @POST("auth/reset-password")
    Call<ApiResponse<Void>> resetPassword(@Body ResetPasswordRequest request);

    @GET("users/me")
    Call<ApiResponse<UserProfile>> getProfile();

    @PUT("users/me")
    Call<ApiResponse<UserProfile>> updateProfile(@Body UpdateProfileRequest request);

    @PUT("users/me/password")
    Call<ApiResponse<Void>> changePassword(@Body ChangePasswordRequest request);

    @GET("dashboard")
    Call<ApiResponse<DashboardData>> getDashboard();

    @POST("scans/qr")
    Call<ApiResponse<PaymentDetails>> scanQr(@Body QrScanRequest request);

    @GET("scans/history")
    Call<ApiResponse<PageResponse<ScanHistoryItem>>> getScanHistory(@Query("page") int page, @Query("size") int size);

    @GET("scans/{id}")
    Call<ApiResponse<PaymentDetails>> getScanDetails(@Path("id") String scanId);

    @GET("receivers/search")
    Call<ApiResponse<PageResponse<ReceiverProfile>>> searchReceivers(@Query("q") String query, @Query("page") int page, @Query("size") int size);

    @GET("unified-search")
    Call<ApiResponse<com.safescan.android.data.model.UnifiedSearchModels.UnifiedSearchResponse>> searchUnifiedReceivers(@Query("q") String query);

    @GET("receivers/{id}")
    Call<ApiResponse<ReceiverProfile>> getReceiver(@Path("id") String receiverId);

    @GET("receivers/{id}/risk")
    Call<ApiResponse<RiskAssessment>> getReceiverRisk(@Path("id") String receiverId);

    @POST("reported-accounts")
    Call<ApiResponse<ReportedAccountItem>> saveReportedAccount(@Body CreateReportedAccountRequest request);

    @GET("reported-accounts")
    Call<ApiResponse<PageResponse<ReportedAccountItem>>> getReportedAccounts(@Query("q") String query, @Query("page") int page, @Query("size") int size);

    @GET("reported-accounts/{id}")
    Call<ApiResponse<ReportedAccountItem>> getReportedAccount(@Path("id") String id);

    @PUT("reported-accounts/{id}")
    Call<ApiResponse<ReportedAccountItem>> updateReportedAccount(@Path("id") String id, @Body UpdateReportedAccountRequest request);

    @DELETE("reported-accounts/{id}")
    Call<ApiResponse<Void>> deleteReportedAccount(@Path("id") String id);

    @POST("reports")
    Call<ApiResponse<ReportResult>> submitReport(@Body CreateReportRequest request);

    @GET("notifications")
    Call<ApiResponse<PageResponse<NotificationItem>>> getNotifications(@Query("page") int page, @Query("size") int size);

    @PUT("notifications/{id}/read")
    Call<ApiResponse<NotificationItem>> markNotificationRead(@Path("id") String id);

    @GET("activity")
    Call<ApiResponse<PageResponse<UserActivityItem>>> getActivity(@Query("page") int page, @Query("size") int size);
}
