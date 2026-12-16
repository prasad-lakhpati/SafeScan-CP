package com.safescan.backend.integration;

import com.safescan.backend.enums.ReceiverType;
import com.safescan.backend.enums.VerificationStatus;
import lombok.Builder;
import lombok.Value;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

@Value
@Builder
public class RiskAssessmentInput {
    UUID receiverProfileId;
    String upiId;
    String displayName;
    ReceiverType receiverType;
    VerificationStatus verificationStatus;
    int totalReportsCount;
    int uniqueReportersCount;
    int totalScansCount;
    BigDecimal totalReportedAmount;
    int highSeverityReportsCount;
    Map<String, Object> featurePayload;
}
