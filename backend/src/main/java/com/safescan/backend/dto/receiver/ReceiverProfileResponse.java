package com.safescan.backend.dto.receiver;

import com.safescan.backend.enums.ReceiverType;
import com.safescan.backend.enums.VerificationStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReceiverProfileResponse {
    private UUID id;
    private String upiId;
    private String displayName;
    private ReceiverType receiverType;
    private VerificationStatus verificationStatus;
    private String dataSource;
    private boolean demo;
    private long totalReports;
    private RiskAssessmentResponse riskAssessment;
    private boolean savedByCurrentUser;
    private UUID savedAccountId;
    private Instant createdAt;
    private Instant updatedAt;
}
