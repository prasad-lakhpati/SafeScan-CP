package com.safescan.android.ml;

import android.content.Context;
import android.util.Log;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtSession;

import com.safescan.android.data.model.ApiModels.ReceiverProfile;
import com.safescan.android.data.model.ApiModels.RiskAssessment;

import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.FloatBuffer;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class LocalRiskAssessmentEngine {

    private static final String TAG = "LocalRiskEngine";
    private static final String MODEL_ASSET_PATH = "models/safescan_risk_model.onnx";

    private final Context context;
    private OrtEnvironment ortEnvironment;
    private OrtSession ortSession;
    private boolean modelLoaded = false;

    public LocalRiskAssessmentEngine(Context context) {
        this.context = context != null ? context.getApplicationContext() : null;
        if (this.context != null) {
            initOnnxModel();
        }
    }

    private synchronized void initOnnxModel() {
        try {
            InputStream is = context.getAssets().open(MODEL_ASSET_PATH);
            byte[] buffer = new byte[is.available()];
            int read = is.read(buffer);
            is.close();

            if (read > 0) {
                ortEnvironment = OrtEnvironment.getEnvironment();
                ortSession = ortEnvironment.createSession(buffer, new OrtSession.SessionOptions());
                modelLoaded = true;
                Log.i(TAG, "Successfully loaded ONNX risk model from assets.");
            }
        } catch (Exception e) {
            Log.w(TAG, "Local ONNX model asset not loaded or unreadable. Will evaluate fallback rules: " + e.getMessage());
            modelLoaded = false;
        }
    }

    public RiskAssessment evaluateRisk(ReceiverProfile profile) {
        if (profile == null) {
            return buildResult("INSUFFICIENT_DATA", null, "No receiver profile data available for assessment.");
        }

        // 8 Input features expected by random_forest.pkl:
        // 1. received_count, 2. sent_count, 3. unique_senders, 4. unique_receivers,
        // 5. big_received_count, 6. big_sent_count, 7. distinct_big_sent_amounts, 8. max_sent_in_one_day
        float reports = profile.totalReports;
        float receivedCount = reports;
        float sentCount = 0.0f;
        float uniqueSenders = reports;
        float uniqueReceivers = 0.0f;
        float bigReceivedCount = reports > 2 ? 1.0f : 0.0f;
        float bigSentCount = 0.0f;
        float distinctBigSentAmounts = 0.0f;
        float maxSentInOneDay = 0.0f;

        float riskScoreValue;

        if (modelLoaded && ortSession != null) {
            try {
                float[] inputData = new float[]{
                        receivedCount, sentCount, uniqueSenders, uniqueReceivers,
                        bigReceivedCount, bigSentCount, distinctBigSentAmounts, maxSentInOneDay
                };
                FloatBuffer floatBuffer = FloatBuffer.wrap(inputData);
                OnnxTensor inputTensor = OnnxTensor.createTensor(ortEnvironment, floatBuffer, new long[]{1, 8});

                OrtSession.Result result = ortSession.run(Collections.singletonMap("float_input", inputTensor));
                float extractedRiskProb = extractRiskProbability(result);
                if (extractedRiskProb >= 0.0f) {
                    riskScoreValue = extractedRiskProb * 100.0f;
                } else {
                    riskScoreValue = calculateHeuristicScore(reports);
                }
                inputTensor.close();
            } catch (Exception e) {
                Log.e(TAG, "ONNX inference error, falling back to rule-based evaluation", e);
                riskScoreValue = calculateHeuristicScore(reports);
            }
        } else {
            riskScoreValue = calculateHeuristicScore(reports);
        }

        return classifyRiskScore(riskScoreValue, reports, profile.upiId);
    }

    @SuppressWarnings("unchecked")
    private float extractRiskProbability(OrtSession.Result result) {
        if (result == null) return -1.0f;
        try {
            // Check for output_probability sequence of maps
            if (result.get("output_probability").isPresent()) {
                Object val = result.get("output_probability").get().getValue();
                if (val instanceof List) {
                    List<?> list = (List<?>) val;
                    if (!list.isEmpty() && list.get(0) instanceof Map) {
                        Map<Long, Float> probMap = (Map<Long, Float>) list.get(0);
                        if (probMap.containsKey(1L)) {
                            return probMap.get(1L);
                        } else if (probMap.containsKey(1)) {
                            return probMap.get(1);
                        }
                    }
                }
            }
            // Fallback for direct tensor probability
            if (result.get(0) != null) {
                Object val0 = result.get(0).getValue();
                if (val0 instanceof float[][]) {
                    float[][] arr = (float[][]) val0;
                    if (arr.length > 0 && arr[0].length > 1) {
                        return arr[0][1];
                    }
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "Could not parse output_probability from ONNX result: " + e.getMessage());
        }
        return -1.0f;
    }

    private float calculateHeuristicScore(float reports) {
        if (reports == 0) return 5.0f;
        if (reports == 1) return 35.0f;
        if (reports >= 2 && reports < 5) return 65.0f;
        return 90.0f;
    }

    public static RiskAssessment classifyRiskScore(float scoreValue, float totalReports, String upiId) {
        BigDecimal bdScore = BigDecimal.valueOf(scoreValue).setScale(2, RoundingMode.HALF_UP);
        double roundedScore = bdScore.doubleValue();

        String status;
        String explanation;

        if (roundedScore < 20.0) {
            status = "SAFE";
            explanation = "Receiver has a low risk profile (" + bdScore.toPlainString() + "% risk). No significant fraud reports detected.";
        } else if (roundedScore <= 80.0) {
            status = "CAUTION";
            explanation = "Exercise caution before paying. Receiver has suspicious indicators or moderate report history (" + bdScore.toPlainString() + "% risk).";
        } else {
            status = "RISKY";
            explanation = "HIGH FRAUD RISK DETECTED (" + bdScore.toPlainString() + "% risk). Receiver has multiple scam or fraud reports. Verify receiver identity before proceeding.";
        }

        RiskAssessment ra = new RiskAssessment();
        ra.riskStatus = status;
        ra.riskScore = bdScore;
        ra.explanation = explanation;
        ra.assessmentSource = "LOCAL_OFFLINE_ML_ENGINE";
        ra.assessedAt = Instant.now().toString();
        return ra;
    }

    private RiskAssessment buildResult(String status, BigDecimal score, String explanation) {
        RiskAssessment ra = new RiskAssessment();
        ra.riskStatus = status;
        ra.riskScore = score;
        ra.explanation = explanation;
        ra.assessmentSource = "LOCAL_OFFLINE_ML_ENGINE";
        ra.assessedAt = Instant.now().toString();
        return ra;
    }

    public synchronized void close() {
        try {
            if (ortSession != null) {
                ortSession.close();
                ortSession = null;
            }
            if (ortEnvironment != null) {
                ortEnvironment.close();
                ortEnvironment = null;
            }
        } catch (Exception e) {
            Log.e(TAG, "Error closing ONNX resources", e);
        }
    }
}
