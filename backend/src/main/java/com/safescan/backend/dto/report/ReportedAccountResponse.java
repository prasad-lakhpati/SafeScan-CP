package com.safescan.backend.dto.report;

import com.safescan.backend.enums.RiskStatus;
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
public class ReportedAccountResponse {
    private UUID id;
    private UUID receiverId;
    private String upiId;
    private String receiverName;
    private VerificationStatus verificationStatus;
    private RiskStatus riskStatus;
    private long totalReports;
    private String nickname;
    private String notes;
    private Instant savedAt;
    private Instant updatedAt;
}
