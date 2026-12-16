package com.safescan.backend.mapper;

import com.safescan.backend.dto.notification.NotificationResponse;
import com.safescan.backend.dto.notification.UserActivityResponse;
import com.safescan.backend.dto.receiver.ReceiverProfileResponse;
import com.safescan.backend.dto.receiver.RiskAssessmentResponse;
import com.safescan.backend.dto.report.ReportResponse;
import com.safescan.backend.dto.report.ReportedAccountResponse;
import com.safescan.backend.dto.scan.ScanHistoryResponse;
import com.safescan.backend.dto.user.UserProfileResponse;
import com.safescan.backend.entity.*;
import com.safescan.backend.enums.RiskStatus;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class DtoMapper {

    public UserProfileResponse toUserProfile(User user) {
        return UserProfileResponse.builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .mobileNumber(user.getMobileNumber())
                .verified(user.isVerified())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .build();
    }

    public RiskAssessmentResponse toRiskAssessmentResponse(UUID receiverId, ReceiverRiskAssessment assessment) {
        if (assessment == null) {
            return RiskAssessmentResponse.builder()
                    .receiverId(receiverId)
                    .riskStatus(RiskStatus.NOT_ASSESSED)
                    .riskScore(null)
                    .explanation("Receiver has not been assessed yet.")
                    .assessmentSource("DEFAULT_FALLBACK")
                    .assessedAt(null)
                    .build();
        }
        return RiskAssessmentResponse.builder()
                .receiverId(receiverId)
                .riskStatus(assessment.getRiskStatus())
                .riskScore(assessment.getRiskScore())
                .explanation(assessment.getExplanation())
                .assessmentSource(assessment.getAssessmentSource())
                .assessedAt(assessment.getAssessedAt())
                .build();
    }

    public ReceiverProfileResponse toReceiverProfileResponse(ReceiverProfile profile,
                                                             long totalReports,
                                                             ReceiverRiskAssessment assessment,
                                                             UUID savedAccountId) {
        return ReceiverProfileResponse.builder()
                .id(profile.getId())
                .upiId(profile.getUpiId())
                .displayName(profile.getDisplayName())
                .receiverType(profile.getReceiverType())
                .verificationStatus(profile.getVerificationStatus())
                .dataSource(profile.getDataSource())
                .demo(profile.isDemo())
                .totalReports(totalReports)
                .riskAssessment(toRiskAssessmentResponse(profile.getId(), assessment))
                .savedByCurrentUser(savedAccountId != null)
                .savedAccountId(savedAccountId)
                .createdAt(profile.getCreatedAt())
                .updatedAt(profile.getUpdatedAt())
                .build();
    }

    public ScanHistoryResponse toScanHistoryResponse(ScanHistory scan) {
        ReceiverProfile rp = scan.getReceiverProfile();
        return ScanHistoryResponse.builder()
                .id(scan.getId())
                .receiverId(rp.getId())
                .upiId(rp.getUpiId())
                .receiverName(rp.getDisplayName())
                .amount(scan.getAmount())
                .amountFromQr(scan.isAmountFromQr())
                .currency(scan.getCurrency())
                .qrSource(scan.getQrSource())
                .assessmentStatus(scan.getAssessmentStatus())
                .scannedAt(scan.getScannedAt())
                .build();
    }

    public ReportedAccountResponse toReportedAccountResponse(UserReportedAccount account,
                                                             RiskStatus riskStatus,
                                                             long totalReports) {
        ReceiverProfile rp = account.getReceiverProfile();
        return ReportedAccountResponse.builder()
                .id(account.getId())
                .receiverId(rp.getId())
                .upiId(rp.getUpiId())
                .receiverName(rp.getDisplayName())
                .verificationStatus(rp.getVerificationStatus())
                .riskStatus(riskStatus != null ? riskStatus : RiskStatus.NOT_ASSESSED)
                .totalReports(totalReports)
                .nickname(account.getNickname())
                .notes(account.getNotes())
                .savedAt(account.getSavedAt())
                .updatedAt(account.getUpdatedAt())
                .build();
    }

    public ReportResponse toReportResponse(ReceiverReport report, UUID savedAccountId) {
        ReceiverProfile rp = report.getReceiverProfile();
        return ReportResponse.builder()
                .id(report.getId())
                .receiverId(rp.getId())
                .upiId(rp.getUpiId())
                .receiverName(rp.getDisplayName())
                .reportCategory(report.getReportCategory())
                .description(report.getDescription())
                .amountInvolved(report.getAmountInvolved())
                .incidentDate(report.getIncidentDate())
                .evidenceReference(report.getEvidenceReference())
                .status(report.getStatus())
                .savedAccountId(savedAccountId)
                .createdAt(report.getCreatedAt())
                .build();
    }

    public NotificationResponse toNotificationResponse(Notification n) {
        return NotificationResponse.builder()
                .id(n.getId())
                .title(n.getTitle())
                .message(n.getMessage())
                .notificationType(n.getNotificationType())
                .relatedReceiverId(n.getRelatedReceiver() != null ? n.getRelatedReceiver().getId() : null)
                .read(n.isRead())
                .readAt(n.getReadAt())
                .createdAt(n.getCreatedAt())
                .build();
    }

    public UserActivityResponse toUserActivityResponse(UserActivity activity) {
        return UserActivityResponse.builder()
                .id(activity.getId())
                .activityType(activity.getActivityType())
                .description(activity.getDescription())
                .metadata(activity.getMetadata())
                .createdAt(activity.getCreatedAt())
                .build();
    }
}
