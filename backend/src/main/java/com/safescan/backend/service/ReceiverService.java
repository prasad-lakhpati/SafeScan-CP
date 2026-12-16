package com.safescan.backend.service;

import com.safescan.backend.dto.common.PageResponse;
import com.safescan.backend.dto.receiver.ReceiverProfileResponse;
import com.safescan.backend.dto.receiver.ReportSummaryResponse;
import com.safescan.backend.dto.receiver.RiskAssessmentResponse;
import com.safescan.backend.entity.*;
import com.safescan.backend.enums.ActivityType;
import com.safescan.backend.enums.ReceiverType;
import com.safescan.backend.enums.VerificationStatus;
import com.safescan.backend.exception.BadRequestException;
import com.safescan.backend.exception.ResourceNotFoundException;
import com.safescan.backend.integration.RiskAssessmentInput;
import com.safescan.backend.integration.RiskAssessmentProvider;
import com.safescan.backend.integration.RiskAssessmentResult;
import com.safescan.backend.mapper.DtoMapper;
import com.safescan.backend.repository.*;
import com.safescan.backend.validation.UpiNormalizer;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ReceiverService {

    private final ReceiverProfileRepository receiverProfileRepository;
    private final ReceiverRiskAssessmentRepository riskAssessmentRepository;
    private final ReceiverFeatureRepository receiverFeatureRepository;
    private final ReceiverReportRepository receiverReportRepository;
    private final UserReportedAccountRepository userReportedAccountRepository;
    private final RiskAssessmentProvider riskAssessmentProvider;
    private final ActivityAndNotificationService activityService;
    private final UserService userService;
    private final DtoMapper mapper;

    @Transactional
    public ReceiverProfile getOrCreateProfile(String rawUpiId, String optionalDisplayName, String dataSource) {
        String normalizedUpi = UpiNormalizer.normalizeUpiId(rawUpiId);
        return receiverProfileRepository.findByUpiIdIgnoreCase(normalizedUpi)
                .map(existing -> {
                    // Only populate displayName if it wasn't already established on the backend
                    if ((existing.getDisplayName() == null || existing.getDisplayName().isBlank())
                            && optionalDisplayName != null && !optionalDisplayName.isBlank()) {
                        existing.setDisplayName(optionalDisplayName.trim());
                        return receiverProfileRepository.save(existing);
                    }
                    return existing;
                })
                .orElseGet(() -> {
                    ReceiverProfile created = ReceiverProfile.builder()
                            .upiId(normalizedUpi)
                            .displayName(optionalDisplayName != null && !optionalDisplayName.isBlank()
                                    ? optionalDisplayName.trim() : null)
                            .receiverType(ReceiverType.UNKNOWN)
                            .verificationStatus(VerificationStatus.UNVERIFIED)
                            .dataSource(dataSource)
                            .demo(false)
                            .build();
                    created = receiverProfileRepository.save(created);
                    ReceiverFeature feature = ReceiverFeature.builder()
                            .receiverProfile(created)
                            .totalReportsCount(0)
                            .uniqueReportersCount(0)
                            .totalScansCount(0)
                            .totalReportedAmount(BigDecimal.ZERO)
                            .highSeverityReportsCount(0)
                            .build();
                    receiverFeatureRepository.save(feature);
                    return created;
                });
    }

    @Transactional
    public PageResponse<ReceiverProfileResponse> searchReceivers(UUID currentUserId, String rawQuery, Pageable pageable) {
        if (rawQuery == null || rawQuery.trim().length() < 2) {
            throw new BadRequestException("INVALID_SEARCH_QUERY", "Search query must be at least 2 characters");
        }
        String query = rawQuery.trim();
        User user = userService.getUserEntity(currentUserId);
        activityService.recordActivity(user, ActivityType.MANUAL_SEARCH,
                "Searched receivers for query: " + query, Map.of("query", query));

        Page<ReceiverProfileResponse> page = receiverProfileRepository
                .searchSharedAndPersonalByQuery(currentUserId, query, pageable)
                .map(rp -> toDetailedResponse(currentUserId, rp));
        return PageResponse.from(page);
    }

    @Transactional(readOnly = true)
    public ReceiverProfileResponse getById(UUID currentUserId, UUID receiverId) {
        ReceiverProfile profile = receiverProfileRepository.findById(receiverId)
                .orElseThrow(() -> new ResourceNotFoundException("Receiver profile not found"));
        return toDetailedResponse(currentUserId, profile);
    }

    @Transactional(readOnly = true)
    public ReceiverProfileResponse getByUpiId(UUID currentUserId, String rawUpiId) {
        String normalizedUpi = UpiNormalizer.normalizeUpiId(rawUpiId);
        ReceiverProfile profile = receiverProfileRepository.findByUpiIdIgnoreCase(normalizedUpi)
                .orElseThrow(() -> new ResourceNotFoundException("Receiver profile not found for UPI ID: " + normalizedUpi));
        return toDetailedResponse(currentUserId, profile);
    }

    @Transactional
    public RiskAssessmentResponse getOrAssessRisk(UUID receiverId) {
        ReceiverProfile profile = receiverProfileRepository.findById(receiverId)
                .orElseThrow(() -> new ResourceNotFoundException("Receiver profile not found"));

        ReceiverRiskAssessment latest = assessAndPersist(profile);
        return mapper.toRiskAssessmentResponse(receiverId, latest);
    }

    @Transactional
    public ReceiverRiskAssessment assessAndPersist(ReceiverProfile profile) {
        ReceiverFeature features = receiverFeatureRepository.findByReceiverProfileId(profile.getId())
                .orElseGet(() -> receiverFeatureRepository.save(ReceiverFeature.builder()
                        .receiverProfile(profile)
                        .build()));

        RiskAssessmentInput input = RiskAssessmentInput.builder()
                .receiverProfileId(profile.getId())
                .upiId(profile.getUpiId())
                .displayName(profile.getDisplayName())
                .receiverType(profile.getReceiverType())
                .verificationStatus(profile.getVerificationStatus())
                .totalReportsCount(features.getTotalReportsCount())
                .uniqueReportersCount(features.getUniqueReportersCount())
                .totalScansCount(features.getTotalScansCount())
                .totalReportedAmount(features.getTotalReportedAmount())
                .highSeverityReportsCount(features.getHighSeverityReportsCount())
                .featurePayload(features.getFeaturePayload())
                .build();

        RiskAssessmentResult result = riskAssessmentProvider.assess(input);

        ReceiverRiskAssessment entity = ReceiverRiskAssessment.builder()
                .receiverProfile(profile)
                .riskStatus(result.getRiskStatus())
                .riskScore(result.getRiskScore())
                .explanation(result.getExplanation())
                .assessmentSource(result.getAssessmentSource())
                .assessedAt(result.getAssessedAt())
                .build();
        return riskAssessmentRepository.save(entity);
    }

    @Transactional(readOnly = true)
    public ReportSummaryResponse getReportSummary(UUID receiverId) {
        ReceiverProfile profile = receiverProfileRepository.findById(receiverId)
                .orElseThrow(() -> new ResourceNotFoundException("Receiver profile not found"));

        long totalReports = receiverReportRepository.countByReceiverProfileId(receiverId);
        long uniqueReporters = receiverReportRepository.countDistinctReportersByReceiverProfileId(receiverId);
        List<Object[]> rows = receiverReportRepository.countByCategoryForReceiver(receiverId);

        Map<String, Long> breakdown = new LinkedHashMap<>();
        for (Object[] row : rows) {
            breakdown.put(String.valueOf(row[0]), ((Number) row[1]).longValue());
        }

        return ReportSummaryResponse.builder()
                .receiverId(profile.getId())
                .upiId(profile.getUpiId())
                .totalReports(totalReports)
                .uniqueReporters(uniqueReporters)
                .categoryBreakdown(breakdown)
                .build();
    }

    public ReceiverProfileResponse toDetailedResponse(UUID currentUserId, ReceiverProfile profile) {
        long totalReports = receiverReportRepository.countByReceiverProfileId(profile.getId());
        ReceiverRiskAssessment latestAssessment = riskAssessmentRepository
                .findTopByReceiverProfileIdOrderByAssessedAtDesc(profile.getId())
                .orElse(null);
        UUID savedAccountId = userReportedAccountRepository
                .findByUserIdAndReceiverProfileId(currentUserId, profile.getId())
                .map(UserReportedAccount::getId)
                .orElse(null);
        return mapper.toReceiverProfileResponse(profile, totalReports, latestAssessment, savedAccountId);
    }
}
