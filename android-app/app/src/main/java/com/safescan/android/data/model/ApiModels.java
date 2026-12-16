package com.safescan.android.data.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public final class ApiModels {

    private ApiModels() {
    }

    public static class ApiResponse<T> {
        public boolean success;
        public String message;
        public String errorCode;
        public T data;
        public Map<String, String> fieldErrors;
        public String timestamp;
    }

    public static class PageResponse<T> {
        public List<T> items;
        public int page;
        public int size;
        public long totalElements;
        public int totalPages;
        public boolean hasNext;
    }

    public static class RegisterRequest {
        public String fullName;
        public String email;
        public String mobileNumber;
        public String password;
        public String confirmPassword;

        public RegisterRequest(String fullName, String email, String mobileNumber, String password, String confirmPassword) {
            this.fullName = fullName;
            this.email = email;
            this.mobileNumber = mobileNumber;
            this.password = password;
            this.confirmPassword = confirmPassword;
        }
    }

    public static class RegisterResponse {
        public String userId;
        public String email;
        public String mobileNumber;
        public boolean verificationRequired;
        public int otpExpiresInMinutes;
    }

    public static class VerifyOtpRequest {
        public String identifier;
        public String otp;
        public String purpose;

        public VerifyOtpRequest(String identifier, String otp, String purpose) {
            this.identifier = identifier;
            this.otp = otp;
            this.purpose = purpose;
        }
    }

    public static class ResendOtpRequest {
        public String identifier;
        public String purpose;

        public ResendOtpRequest(String identifier, String purpose) {
            this.identifier = identifier;
            this.purpose = purpose;
        }
    }

    public static class LoginRequest {
        public String identifier;
        public String password;
        public String deviceInfo;

        public LoginRequest(String identifier, String password, String deviceInfo) {
            this.identifier = identifier;
            this.password = password;
            this.deviceInfo = deviceInfo;
        }
    }

    public static class RefreshTokenRequest {
        public String refreshToken;
        public String deviceInfo;

        public RefreshTokenRequest(String refreshToken, String deviceInfo) {
            this.refreshToken = refreshToken;
            this.deviceInfo = deviceInfo;
        }
    }

    public static class LogoutRequest {
        public String refreshToken;

        public LogoutRequest(String refreshToken) {
            this.refreshToken = refreshToken;
        }
    }

    public static class ForgotPasswordRequest {
        public String identifier;

        public ForgotPasswordRequest(String identifier) {
            this.identifier = identifier;
        }
    }

    public static class ResetPasswordRequest {
        public String identifier;
        public String otp;
        public String newPassword;
        public String confirmPassword;

        public ResetPasswordRequest(String identifier, String otp, String newPassword, String confirmPassword) {
            this.identifier = identifier;
            this.otp = otp;
            this.newPassword = newPassword;
            this.confirmPassword = confirmPassword;
        }
    }

    public static class UserProfile implements Serializable {
        public String id;
        public String fullName;
        public String email;
        public String mobileNumber;
        public boolean verified;
        public String createdAt;
        public String updatedAt;
    }

    public static class AuthTokenResponse {
        public String accessToken;
        public String refreshToken;
        public String tokenType;
        public long expiresInSeconds;
        public UserProfile user;
    }

    public static class UpdateProfileRequest {
        public String fullName;
        public String mobileNumber;

        public UpdateProfileRequest(String fullName, String mobileNumber) {
            this.fullName = fullName;
            this.mobileNumber = mobileNumber;
        }
    }

    public static class ChangePasswordRequest {
        public String currentPassword;
        public String newPassword;
        public String confirmPassword;

        public ChangePasswordRequest(String currentPassword, String newPassword, String confirmPassword) {
            this.currentPassword = currentPassword;
            this.newPassword = newPassword;
            this.confirmPassword = confirmPassword;
        }
    }

    public static class RiskAssessment implements Serializable {
        public String receiverId;
        public String riskStatus;
        public BigDecimal riskScore;
        public String explanation;
        public String assessmentSource;
        public String assessedAt;
    }

    public static class ReceiverProfile implements Serializable {
        public String id;
        public String upiId;
        public String displayName;
        public String receiverType;
        public String verificationStatus;
        public String dataSource;
        public boolean demo;
        public long totalReports;
        public RiskAssessment riskAssessment;
        public boolean savedByCurrentUser;
        public String savedAccountId;
        public String createdAt;
        public String updatedAt;
    }

    public static class QrScanRequest {
        public String rawQrPayload;
        public String qrSource;

        public QrScanRequest(String rawQrPayload, String qrSource) {
            this.rawQrPayload = rawQrPayload;
            this.qrSource = qrSource;
        }
    }

    public static class PaymentDetails implements Serializable {
        public String scanId;
        public ReceiverProfile receiver;
        public BigDecimal amount;
        public boolean amountFromQr;
        public String currency;
        public String transactionReference;
        public String merchantCode;
        public String qrSource;
        public String assessmentStatus;
        public String scannedAt;
        public String safetyDisclaimer;
    }

    public static class ScanHistoryItem implements Serializable {
        public String id;
        public String receiverId;
        public String upiId;
        public String receiverName;
        public BigDecimal amount;
        public boolean amountFromQr;
        public String currency;
        public String qrSource;
        public String assessmentStatus;
        public String scannedAt;
    }

    public static class CreateReportedAccountRequest {
        public String upiId;
        public String receiverName;
        public String nickname;
        public String notes;

        public CreateReportedAccountRequest(String upiId, String receiverName, String nickname, String notes) {
            this.upiId = upiId;
            this.receiverName = receiverName;
            this.nickname = nickname;
            this.notes = notes;
        }
    }

    public static class UpdateReportedAccountRequest {
        public String nickname;
        public String notes;

        public UpdateReportedAccountRequest(String nickname, String notes) {
            this.nickname = nickname;
            this.notes = notes;
        }
    }

    public static class ReportedAccountItem implements Serializable {
        public String id;
        public String receiverId;
        public String upiId;
        public String receiverName;
        public String verificationStatus;
        public String riskStatus;
        public long totalReports;
        public String nickname;
        public String notes;
        public String savedAt;
        public String updatedAt;
    }

    public static class CreateReportRequest {
        public String upiId;
        public String receiverName;
        public String reportCategory;
        public String description;
        public BigDecimal amountInvolved;
        public String incidentDate;
        public String evidenceReference;
        public boolean saveToPersonalList;
        public String personalNickname;
        public String personalNotes;
    }

    public static class ReportResult {
        public String id;
        public String receiverId;
        public String upiId;
        public String receiverName;
        public String reportCategory;
        public String status;
        public String savedAccountId;
        public String createdAt;
    }

    public static class NotificationItem implements Serializable {
        public String id;
        public String title;
        public String message;
        public String notificationType;
        public String relatedReceiverId;
        public boolean read;
        public String readAt;
        public String createdAt;
    }

    public static class UserActivityItem implements Serializable {
        public String id;
        public String activityType;
        public String description;
        public String createdAt;
    }

    public static class DashboardData {
        public String fullName;
        public long totalScans;
        public long totalReportedAccounts;
        public long suspiciousReceiversIdentified;
        public long unreadNotifications;
        public List<ScanHistoryItem> recentScans;
        public List<ReportedAccountItem> recentReportedAccounts;
        public List<NotificationItem> securityAlerts;
        public List<UserActivityItem> recentActivity;
    }
}
