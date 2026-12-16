package com.safescan.backend.dto.receiver;

import com.safescan.backend.enums.RiskStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RiskAssessmentResponse {
    private UUID receiverId;
    private RiskStatus riskStatus;
    private BigDecimal riskScore;
    private String explanation;
    private String assessmentSource;
    private Instant assessedAt;
}
