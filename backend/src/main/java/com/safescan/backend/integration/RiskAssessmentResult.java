package com.safescan.backend.integration;

import com.safescan.backend.enums.RiskStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RiskAssessmentResult {
    private RiskStatus riskStatus;
    private BigDecimal riskScore;
    private String explanation;
    private String assessmentSource;
    private Instant assessedAt;
}
