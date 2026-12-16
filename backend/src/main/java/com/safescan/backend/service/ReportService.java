package com.safescan.backend.service;

import com.safescan.backend.dto.report.CreateReportRequest;
import com.safescan.backend.dto.report.ReportResponse;
import com.safescan.backend.entity.*;
import com.safescan.backend.enums.ActivityType;
import com.safescan.backend.enums.NotificationType;
import com.safescan.backend.enums.ReportCategory;
import com.safescan.backend.enums.ReportStatus;
import com.safescan.backend.mapper.DtoMapper;
import com.safescan.backend.repository.ReceiverFeatureRepository;
import com.safescan.backend.repository.ReceiverReportRepository;
import com.safescan.backend.repository.UserReportedAccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final ReceiverReportRepository reportRepository;
    private final ReceiverFeatureRepository featureRepository;
    private final UserReportedAccountRepository userReportedAccountRepository;
    private final ReceiverService receiverService;
    private final UserService userService;
    private final ActivityAndNotificationService activityService;
    private final DtoMapper mapper;

    @Transactional
    public ReportResponse submitReport(UUID currentUserId, CreateReportRequest request) {
        User user = userService.getUserEntity(currentUserId);
        ReceiverProfile profile = receiverService.getOrCreateProfile(
                request.getUpiId(), request.getReceiverName(), "USER_SUBMITTED");

        ReceiverReport report = ReceiverReport.builder()
                .user(user)
                .receiverProfile(profile)
                .reportCategory(request.getReportCategory())
                .description(request.getDescription().trim())
                .amountInvolved(request.getAmountInvolved())
                .incidentDate(request.getIncidentDate())
                .evidenceReference(request.getEvidenceReference() != null ? request.getEvidenceReference().trim() : null)
                .status(ReportStatus.SUBMITTED)
                .build();
        report = reportRepository.save(report);

        // Update aggregated receiver features for ML pipeline
        ReceiverFeature feature = featureRepository.findByReceiverProfileId(profile.getId())
                .orElseGet(() -> ReceiverFeature.builder().receiverProfile(profile).build());
        long totalReports = reportRepository.countByReceiverProfileId(profile.getId());
        long uniqueReporters = reportRepository.countDistinctReportersByReceiverProfileId(profile.getId());
        feature.setTotalReportsCount((int) totalReports);
        feature.setUniqueReportersCount((int) uniqueReporters);
        if (request.getAmountInvolved() != null) {
            BigDecimal currentTotal = feature.getTotalReportedAmount() != null ? feature.getTotalReportedAmount() : BigDecimal.ZERO;
            feature.setTotalReportedAmount(currentTotal.add(request.getAmountInvolved()));
        }
        if (request.getReportCategory() == ReportCategory.PAYMENT_FRAUD
                || request.getReportCategory() == ReportCategory.SCAM
                || request.getReportCategory() == ReportCategory.IMPERSONATION) {
            feature.setHighSeverityReportsCount(feature.getHighSeverityReportsCount() + 1);
        }
        feature.setLastReportedAt(Instant.now());
        featureRepository.save(feature);

        UUID savedAccountId = null;
        if (request.isSaveToPersonalList()) {
            UserReportedAccount saved = userReportedAccountRepository
                    .findByUserIdAndReceiverProfileId(currentUserId, profile.getId())
                    .orElseGet(() -> UserReportedAccount.builder()
                            .user(user)
                            .receiverProfile(profile)
                            .build());
            if (request.getPersonalNickname() != null && !request.getPersonalNickname().isBlank()) {
                saved.setNickname(request.getPersonalNickname().trim());
            } else if (saved.getNickname() == null && profile.getDisplayName() != null) {
                saved.setNickname(profile.getDisplayName());
            }
            if (request.getPersonalNotes() != null && !request.getPersonalNotes().isBlank()) {
                saved.setNotes(request.getPersonalNotes().trim());
            }
            saved = userReportedAccountRepository.save(saved);
            savedAccountId = saved.getId();
        }

        activityService.recordActivity(user, ActivityType.REPORT_SUBMITTED,
                "Submitted " + request.getReportCategory() + " report for " + profile.getUpiId(),
                Map.of("upiId", profile.getUpiId(), "category", request.getReportCategory().name()));

        activityService.createNotification(
                user,
                "Report Submitted",
                "Your report for " + profile.getUpiId() + " (" + request.getReportCategory() + ") has been recorded.",
                NotificationType.REPORT_SUBMITTED,
                profile
        );

        return mapper.toReportResponse(report, savedAccountId);
    }
}
