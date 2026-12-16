package com.safescan.backend.integration;

import com.safescan.backend.config.AppProperties;
import com.safescan.backend.enums.RiskStatus;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Instant;

@Slf4j
@Component
public class DefaultRiskAssessmentProvider implements RiskAssessmentProvider {

    private static final String FALLBACK_SOURCE = "DEFAULT_FALLBACK";
    private final AppProperties appProperties;
    private final RestClient restClient;

    public DefaultRiskAssessmentProvider(AppProperties appProperties) {
        this.appProperties = appProperties;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(appProperties.getMl().getConnectTimeoutMs());
        factory.setReadTimeout(appProperties.getMl().getReadTimeoutMs());
        this.restClient = RestClient.builder()
                .requestFactory(factory)
                .build();
    }

    @Override
    public RiskAssessmentResult assess(RiskAssessmentInput input) {
        AppProperties.Ml ml = appProperties.getMl();
        if (!ml.isEnabled() || ml.getBaseUrl() == null || ml.getBaseUrl().isBlank()) {
            return fallbackResult("External ML risk assessment service is not configured. Receiver has not been scored.");
        }

        try {
            String endpoint = ml.getBaseUrl().replaceAll("/+$", "") + "/assess";
            RestClient.RequestBodySpec req = restClient.post()
                    .uri(endpoint)
                    .contentType(MediaType.APPLICATION_JSON);
            if (ml.getApiKey() != null && !ml.getApiKey().isBlank()) {
                req.header("X-API-Key", ml.getApiKey());
            }
            RiskAssessmentResult remote = req.body(input).retrieve().body(RiskAssessmentResult.class);
            if (remote == null || remote.getRiskStatus() == null) {
                return fallbackResult("External ML service returned an empty assessment.");
            }
            if (remote.getAssessedAt() == null) {
                remote.setAssessedAt(Instant.now());
            }
            if (remote.getAssessmentSource() == null || remote.getAssessmentSource().isBlank()) {
                remote.setAssessmentSource("EXTERNAL_ML_SERVICE");
            }
            return remote;
        } catch (Exception ex) {
            log.warn("External ML risk assessment failed for upiId={}: {}", input.getUpiId(), ex.getMessage());
            return fallbackResult("External ML risk assessment service is temporarily unavailable.");
        }
    }

    private RiskAssessmentResult fallbackResult(String explanation) {
        return RiskAssessmentResult.builder()
                .riskStatus(RiskStatus.NOT_ASSESSED)
                .riskScore(null)
                .explanation(explanation)
                .assessmentSource(FALLBACK_SOURCE)
                .assessedAt(Instant.now())
                .build();
    }
}
