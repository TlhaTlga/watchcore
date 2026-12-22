package com.watchcore.monitorresult.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.List;
import java.util.Map;

@Getter
@Builder
public class FingerprintResponse {

    private String fingerprintHash;

    private Boolean baselineReady;

    private Integer baselineSampleSize;

    private Double anomalyScore;

    private Boolean anomalous;

    private Map<String, Double> features;

    private Map<String, Double> baselineMedians;

    private Map<String, Double> deviationScores;

    private List<String> reasons;
}
