package com.watchcore.aianalysis.model;

import com.watchcore.monitor.enums.MonitorStatus;
import com.watchcore.monitor.enums.MonitorType;

import java.util.List;
import java.util.Map;

public record AiExplanationContext(
        MonitorType monitorType,
        MonitorStatus status,
        Integer statusCode,
        String errorType,
        boolean baselineReady,
        int baselineSampleSize,
        double anomalyScore,
        Map<String, Double> features,
        Map<String, Double> baselineMedians,
        Map<String, Double> deviationScores,
        List<String> reasons
) {

    public AiExplanationContext {
        features = Map.copyOf(features);
        baselineMedians = Map.copyOf(baselineMedians);
        deviationScores = Map.copyOf(deviationScores);
        reasons = List.copyOf(reasons);
    }
}
