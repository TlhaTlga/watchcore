package com.watchcore.fingerprint.service;

import com.watchcore.fingerprint.model.FingerprintAnalysis;
import com.watchcore.monitor.enums.MonitorStatus;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RobustBaselineAnalyzerTests {

    private final RobustBaselineAnalyzer analyzer =
            new RobustBaselineAnalyzer();

    @Test
    void keepsLearningUntilTenComparableSamplesExist() {
        FingerprintAnalysis analysis = analyzer.analyze(
                Map.of("responseTimeMs", 100.0),
                history(9, 100),
                MonitorStatus.UP,
                null
        );

        assertFalse(analysis.baselineReady());
        assertFalse(analysis.anomalous());
        assertTrue(analysis.reasons().contains("BASELINE_LEARNING"));
    }

    @Test
    void acceptsValueCloseToRobustBaseline() {
        FingerprintAnalysis analysis = analyzer.analyze(
                Map.of("responseTimeMs", 104.0),
                history(12, 100),
                MonitorStatus.UP,
                null
        );

        assertTrue(analysis.baselineReady());
        assertFalse(analysis.anomalous());
    }

    @Test
    void detectsLargeMetricDeviation() {
        FingerprintAnalysis analysis = analyzer.analyze(
                Map.of("responseTimeMs", 500.0),
                history(12, 100),
                MonitorStatus.UP,
                null
        );

        assertTrue(analysis.baselineReady());
        assertTrue(analysis.anomalous());
        assertTrue(
                analysis.reasons()
                        .contains("DEVIATION_RESPONSE_TIME_MS")
        );
    }

    @Test
    void marksDownResultAnomalousBeforeBaselineIsReady() {
        FingerprintAnalysis analysis = analyzer.analyze(
                Map.of(),
                List.of(),
                MonitorStatus.DOWN,
                "CONNECTION_TIMEOUT"
        );

        assertFalse(analysis.baselineReady());
        assertTrue(analysis.anomalous());
        assertTrue(analysis.reasons().contains("STATUS_DOWN"));
        assertTrue(
                analysis.reasons()
                        .contains("ERROR_CONNECTION_TIMEOUT")
        );
    }

    private List<Map<String, Double>> history(
            int sampleCount,
            int center
    ) {
        List<Map<String, Double>> history = new ArrayList<>();

        for (int index = 0; index < sampleCount; index++) {
            double value = center + (index % 5) - 2;
            history.add(Map.of("responseTimeMs", value));
        }

        return history;
    }
}
