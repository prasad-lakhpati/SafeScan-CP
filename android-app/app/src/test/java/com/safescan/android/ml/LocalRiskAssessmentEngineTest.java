package com.safescan.android.ml;

import com.safescan.android.data.model.ApiModels.RiskAssessment;
import org.junit.Test;

import static org.junit.Assert.*;

public class LocalRiskAssessmentEngineTest {

    @Test
    public void testRiskClassificationBoundaries() {
        // 1. Score 19.99% -> SAFE
        RiskAssessment safeResult = LocalRiskAssessmentEngine.classifyRiskScore(19.99f, 0, "test@okaxis");
        assertEquals("SAFE", safeResult.riskStatus);
        assertTrue(safeResult.explanation.contains("low risk"));

        // 2. Score 20.00% -> CAUTION
        RiskAssessment cautionBoundaryLow = LocalRiskAssessmentEngine.classifyRiskScore(20.00f, 1, "test@okaxis");
        assertEquals("CAUTION", cautionBoundaryLow.riskStatus);

        // 3. Score 50.00% -> CAUTION
        RiskAssessment cautionMid = LocalRiskAssessmentEngine.classifyRiskScore(50.00f, 2, "test@okaxis");
        assertEquals("CAUTION", cautionMid.riskStatus);

        // 4. Score 80.00% -> CAUTION
        RiskAssessment cautionBoundaryHigh = LocalRiskAssessmentEngine.classifyRiskScore(80.00f, 3, "test@okaxis");
        assertEquals("CAUTION", cautionBoundaryHigh.riskStatus);

        // 5. Score 80.01% -> RISKY
        RiskAssessment riskyResult = LocalRiskAssessmentEngine.classifyRiskScore(80.01f, 5, "test@okaxis");
        assertEquals("RISKY", riskyResult.riskStatus);
        assertTrue(riskyResult.explanation.contains("HIGH FRAUD RISK"));
    }

    @Test
    public void testEvaluateRiskWithNullProfile() {
        LocalRiskAssessmentEngine engine = new LocalRiskAssessmentEngine(null);
        RiskAssessment result = engine.evaluateRisk(null);
        assertNotNull(result);
        assertEquals("INSUFFICIENT_DATA", result.riskStatus);
    }
}
