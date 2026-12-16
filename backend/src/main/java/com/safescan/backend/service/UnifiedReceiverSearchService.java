package com.safescan.backend.service;

import com.safescan.backend.dto.search.UnifiedSearchResponse;
import com.safescan.backend.dto.search.UnifiedSearchResultItem;
import com.safescan.backend.entity.ReceiverProfile;
import com.safescan.backend.entity.ReceiverRiskAssessment;
import com.safescan.backend.entity.manual.ManualReceiver;
import com.safescan.backend.enums.ActivityType;
import com.safescan.backend.enums.RiskStatus;
import com.safescan.backend.exception.BadRequestException;
import com.safescan.backend.repository.ReceiverProfileRepository;
import com.safescan.backend.repository.ReceiverReportRepository;
import com.safescan.backend.repository.ReceiverRiskAssessmentRepository;
import com.safescan.backend.repository.manual.ManualReceiverRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class UnifiedReceiverSearchService {

    private final ReceiverProfileRepository primaryRepo;
    private final ReceiverReportRepository primaryReportRepo;
    private final ReceiverRiskAssessmentRepository primaryRiskRepo;

    private final ManualReceiverRepository manualRepo;

    private final UserService userService;
    private final ActivityAndNotificationService activityService;

    public UnifiedSearchResponse searchBothDatabases(UUID currentUserId, String rawQuery) {
        if (rawQuery == null || rawQuery.trim().length() < 2) {
            throw new BadRequestException("INVALID_SEARCH_QUERY", "Search query must be at least 2 characters");
        }
        String query = rawQuery.trim();

        // Log activity (auth check handled by Controller/SecurityContext)
        var user = userService.getUserEntity(currentUserId);
        activityService.recordActivity(user, ActivityType.MANUAL_SEARCH,
                "Unified search for query: " + query, Map.of("query", query));

        List<UnifiedSearchResultItem> combinedResults = new ArrayList<>();
        boolean primarySuccess = false;
        boolean manualSuccess = false;

        // 1. Search Primary (QR) Database
        try {
            Page<ReceiverProfile> qrPage = primaryRepo.searchSharedAndPersonalByQuery(currentUserId, query, PageRequest.of(0, 15));
            for (ReceiverProfile rp : qrPage.getContent()) {
                long reports = primaryReportRepo.countByReceiverProfileId(rp.getId());
                RiskStatus riskLevel = primaryRiskRepo.findTopByReceiverProfileIdOrderByAssessedAtDesc(rp.getId())
                        .map(ReceiverRiskAssessment::getRiskStatus)
                        .orElse(RiskStatus.NOT_ASSESSED);

                combinedResults.add(UnifiedSearchResultItem.builder()
                        .source("QR")
                        .sourceRecordId(rp.getId().toString())
                        .upiId(rp.getUpiId())
                        .receiverName(rp.getDisplayName())
                        .phoneNumber(null) // QR profiles don't store phone number natively in this schema
                        .reportCount(reports)
                        .riskLevel(riskLevel)
                        .status(rp.getVerificationStatus().name())
                        .build());
            }
            primarySuccess = true;
        } catch (Exception e) {
            log.error("Failed to search Primary QR Database", e);
        }

        // 2. Search Secondary (Manual) Database
        try {
            Page<ManualReceiver> manualPage = manualRepo.searchByQuery(query, PageRequest.of(0, 15));
            for (ManualReceiver mr : manualPage.getContent()) {
                // Determine risk level based on simple rule-based approach as requested
                RiskStatus riskLevel = calculateManualRisk(mr.getReportCount());

                combinedResults.add(UnifiedSearchResultItem.builder()
                        .source("MANUAL")
                        .sourceRecordId(mr.getId().toString())
                        .upiId(mr.getUpiId())
                        .receiverName(mr.getUpiName())
                        .phoneNumber(mr.getPhoneNumber())
                        .reportCount(mr.getReportCount() != null ? mr.getReportCount() : 0)
                        .riskLevel(riskLevel)
                        .status(mr.getStatus())
                        .build());
            }
            manualSuccess = true;
        } catch (Exception e) {
            log.error("Failed to search Neon Manual Database", e);
        }

        return UnifiedSearchResponse.builder()
                .query(query)
                .complete(primarySuccess && manualSuccess)
                .results(combinedResults)
                .build();
    }

    private RiskStatus calculateManualRisk(Integer reportCount) {
        if (reportCount == null || reportCount == 0) return RiskStatus.SAFE;
        if (reportCount == 1) return RiskStatus.SUSPICIOUS;
        return RiskStatus.DANGEROUS; // 2+ reports
    }
}
