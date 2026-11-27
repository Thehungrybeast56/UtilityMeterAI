package com.utilitymeter;

import java.util.HashMap;
import java.util.Map;

public class FraudDetector {

    private static final Map<String, Double> previousReadings = new HashMap<>();

    public static FraudAnalysisResult analyzeReading(String meterId, double currentReading) {
        // If this is the first time seeing this meter, set a smart baseline 
        // so it doesn't trigger a false alarm on the first run.
        if (!previousReadings.containsKey(meterId)) {
            // Assume previous reading was 50 units lower (normal consumption)
            previousReadings.put(meterId, currentReading - 50.0);
        }

        double prevReading = previousReadings.get(meterId);

        // Rule 1: Negative Consumption (Meter Rollback Fraud)
        if (currentReading < prevReading) {
            return new FraudAnalysisResult(
                true, 
                "HIGH RISK: Meter Rollback Detected! Current reading (" + currentReading + 
                ") is lower than previous billing cycle (" + prevReading + ")."
            );
        }

        // Rule 2: Zero Consumption Flatline (Bypassing / Tampering)
        double consumptionDelta = currentReading - prevReading;
        if (prevReading > 100 && consumptionDelta == 0.0) {
            return new FraudAnalysisResult(
                true, 
                "MEDIUM RISK: Zero Consumption Flatline. Active meter shows zero usage increase since last cycle."
            );
        }

        // Rule 3: Abnormal Spike (Possible Shunt / Calibration Tampering)
        if (consumptionDelta > 1000.0) {
            return new FraudAnalysisResult(
                true, 
                "MEDIUM RISK: Abnormal Consumption Spike (" + consumptionDelta + " units). Inspect for meter shunting."
            );
        }

        // Normal Behavior - update the baseline for the next cycle
        previousReadings.put(meterId, currentReading);
        return new FraudAnalysisResult(
            false, 
            "NORMAL: Consumption delta (" + String.format("%.1f", consumptionDelta) + " units) within expected parameters."
        );
    }

    // Optional: Method to force a fake fraud scenario for your presentation demo
    public static void simulateRollbackFraud(String meterId, double fakePreviousReading) {
        previousReadings.put(meterId, fakePreviousReading);
    }

    public static class FraudAnalysisResult {
        private final boolean isFraudulent;
        private final String message;

        public FraudAnalysisResult(boolean isFraudulent, String message) {
            this.isFraudulent = isFraudulent;
            this.message = message;
        }

        public boolean isFraudulent() { return isFraudulent; }
        public String getMessage() { return message; }
    }
}