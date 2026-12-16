package com.safescan.backend.service;

import com.safescan.backend.dto.common.PageResponse;
import com.safescan.backend.dto.receiver.ReceiverProfileResponse;
import com.safescan.backend.dto.scan.PaymentDetailsResponse;
import com.safescan.backend.dto.scan.QrScanRequest;
import com.safescan.backend.dto.scan.ScanHistoryResponse;
import com.safescan.backend.entity.*;
import com.safescan.backend.enums.ActivityType;
import com.safescan.backend.enums.RiskStatus;
import com.safescan.backend.exception.ResourceNotFoundException;
import com.safescan.backend.mapper.DtoMapper;
import com.safescan.backend.repository.ReceiverFeatureRepository;
import com.safescan.backend.repository.ScanHistoryRepository;
import com.safescan.backend.validation.UpiNormalizer;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ScanService {

    public static final String SAFETY_DISCLAIMER =
            "SafeScan provides fraud awareness and risk indicators only and does not guarantee transaction safety. "
            + "Always verify the receiver independently before approving any UPI payment.";

    private final ScanHistoryRepository scanHistoryRepository;
    private final ReceiverFeatureRepository receiverFeatureRepository;
    private final ReceiverService receiverService;
    private final UserService userService;
    private final ActivityAndNotificationService activityService;
    private final DtoMapper mapper;

    @Transactional
    public PaymentDetailsResponse processQrScan(UUID currentUserId, QrScanRequest request) {
        UpiNormalizer.ParsedUpiUri parsed = UpiNormalizer.parseUpiUri(request.getRawQrPayload());
        User user = userService.getUserEntity(currentUserId);

        ReceiverProfile profile = receiverService.getOrCreateProfile(
                parsed.getUpiId(),
                parsed.getReceiverName(),
                "QR_SCAN"
        );

        // Separate operation: assess receiver risk independently of QR syntax validation
        ReceiverRiskAssessment assessment = receiverService.assessAndPersist(profile);
        RiskStatus riskStatus = assessment.getRiskStatus();

        // Update receiver scan counters
        receiverFeatureRepository.findByReceiverProfileId(profile.getId()).ifPresent(feature -> {
            feature.setTotalScansCount(feature.getTotalScansCount() + 1);
            feature.setLastScannedAt(Instant.now());
            receiverFeatureRepository.save(feature);
        });

        ScanHistory scan = ScanHistory.builder()
                .user(user)
                .receiverProfile(profile)
                .amount(parsed.getAmount())
                .amountFromQr(parsed.isAmountFromQr())
                .currency(parsed.getCurrency())
                .transactionReference(parsed.getTransactionReference())
                .merchantCode(parsed.getMerchantCode())
                .qrSource(request.getQrSource())
                .rawQrPayload(request.getRawQrPayload())
                .assessmentStatus(riskStatus)
                .build();
        scan = scanHistoryRepository.save(scan);

        activityService.recordActivity(user, ActivityType.QR_SCAN,
                "Scanned UPI QR for " + profile.getUpiId(),
                Map.of("upiId", profile.getUpiId(), "riskStatus", riskStatus.name()));

        ReceiverProfileResponse receiverResponse = receiverService.toDetailedResponse(currentUserId, profile);

        return PaymentDetailsResponse.builder()
                .scanId(scan.getId())
                .receiver(receiverResponse)
                .amount(scan.getAmount())
                .amountFromQr(scan.isAmountFromQr())
                .currency(scan.getCurrency())
                .transactionReference(scan.getTransactionReference())
                .merchantCode(scan.getMerchantCode())
                .qrSource(scan.getQrSource())
                .assessmentStatus(scan.getAssessmentStatus())
                .scannedAt(scan.getScannedAt())
                .safetyDisclaimer(SAFETY_DISCLAIMER)
                .build();
    }

    @Transactional(readOnly = true)
    public PageResponse<ScanHistoryResponse> getScanHistory(UUID currentUserId, Pageable pageable) {
        Page<ScanHistoryResponse> page = scanHistoryRepository
                .findByUserIdOrderByScannedAtDesc(currentUserId, pageable)
                .map(mapper::toScanHistoryResponse);
        return PageResponse.from(page);
    }

    @Transactional(readOnly = true)
    public PaymentDetailsResponse getScanDetails(UUID currentUserId, UUID scanId) {
        ScanHistory scan = scanHistoryRepository.findByIdAndUserId(scanId, currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Scan record not found"));
        ReceiverProfileResponse receiverResponse = receiverService.toDetailedResponse(
                currentUserId, scan.getReceiverProfile());

        return PaymentDetailsResponse.builder()
                .scanId(scan.getId())
                .receiver(receiverResponse)
                .amount(scan.getAmount())
                .amountFromQr(scan.isAmountFromQr())
                .currency(scan.getCurrency())
                .transactionReference(scan.getTransactionReference())
                .merchantCode(scan.getMerchantCode())
                .qrSource(scan.getQrSource())
                .assessmentStatus(scan.getAssessmentStatus())
                .scannedAt(scan.getScannedAt())
                .safetyDisclaimer(SAFETY_DISCLAIMER)
                .build();
    }
}
