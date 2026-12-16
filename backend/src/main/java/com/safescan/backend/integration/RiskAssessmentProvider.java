package com.safescan.backend.integration;

public interface RiskAssessmentProvider {
    RiskAssessmentResult assess(RiskAssessmentInput input);
}
