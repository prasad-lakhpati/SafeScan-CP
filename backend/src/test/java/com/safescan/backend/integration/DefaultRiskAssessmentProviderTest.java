package com.safescan.backend.integration;

import com.safescan.backend.config.AppProperties;
import com.safescan.backend.enums.ReceiverType;
import com.safescan.backend.enums.RiskStatus;
import com.safescan.backend.enums.VerificationStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class DefaultRiskAssessmentProviderTest {

    @Test
    void returnsNotAssessedWhenMlDisabled() {
        AppProperties props = new AppProperties();
        props.getMl().setEnabled(false);

        DefaultRiskAssessmentProvider provider = new DefaultRiskAssessmentProvider(props);
        RiskAssessmentResult result = provider.assess(RiskAssessmentInput.builder()
                .receiverProfileId(UUID.randomUUID())
                .upiId("test@okicici")
                .receiverType(ReceiverType.UNKNOWN)
                .verificationStatus(VerificationStatus.UNVERIFIED)
                .totalReportsCount(0)
                .totalReportedAmount(BigDecimal.ZERO)
                .build());

        assertEquals(RiskStatus.NOT_ASSESSED, result.getRiskStatus());
        assertNull(result.getRiskScore());
        assertEquals("DEFAULT_FALLBACK", result.getAssessmentSource());
        assertNotNull(result.getAssessedAt());
    }

    @Test
    void fallsBackSafelyWhenExternalMlServiceUnreachable() {
        AppProperties props = new AppProperties();
        props.getMl().setEnabled(true);
        props.getMl().setBaseUrl("http://127.0.0.1:59999");
        props.getMl().setConnectTimeoutMs(300);
        props.getMl().setReadTimeoutMs(300);

        DefaultRiskAssessmentProvider provider = new DefaultRiskAssessmentProvider(props);
        RiskAssessmentResult result = provider.assess(RiskAssessmentInput.builder()
                .receiverProfileId(UUID.randomUUID())
                .upiId("test@okicici")
                .build());

        assertEquals(RiskStatus.NOT_ASSESSED, result.getRiskStatus());
        assertNull(result.getRiskScore());
        assertEquals("DEFAULT_FALLBACK", result.getAssessmentSource());
    }
}
