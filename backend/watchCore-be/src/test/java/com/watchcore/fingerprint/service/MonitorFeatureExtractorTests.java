package com.watchcore.fingerprint.service;

import com.watchcore.monitorresult.entity.MonitorResult;
import com.watchcore.monitorresult.entity.PingMetric;
import com.watchcore.monitorresult.entity.ServerMetric;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class MonitorFeatureExtractorTests {

    private final MonitorFeatureExtractor featureExtractor =
            new MonitorFeatureExtractor();

    @Test
    void extractsOnlyAvailablePingFeatures() {
        MonitorResult result = MonitorResult.builder()
                .responseTime(18L)
                .pingMetric(PingMetric.builder()
                        .packetLossPercent(25.0)
                        .avgRtt(18.4)
                        .jitter(2.1)
                        .build())
                .build();

        Map<String, Double> features =
                featureExtractor.extract(result);

        assertEquals(18.0, features.get("responseTimeMs"));
        assertEquals(
                25.0,
                features.get("pingPacketLossPercent")
        );
        assertEquals(18.4, features.get("pingAvgRttMs"));
        assertFalse(features.containsKey("httpStatusCode"));
    }

    @Test
    void extractsAgentResourceFeatures() {
        MonitorResult result = MonitorResult.builder()
                .serverMetric(ServerMetric.builder()
                        .cpuUsage(new BigDecimal("81.5"))
                        .memoryUsage(new BigDecimal("67.2"))
                        .diskUsage(new BigDecimal("44.8"))
                        .uptime(3600L)
                        .loadAverage(new BigDecimal("1.75"))
                        .processCount(140)
                        .build())
                .build();

        Map<String, Double> features =
                featureExtractor.extract(result);

        assertEquals(81.5, features.get("cpuUsagePercent"));
        assertEquals(67.2, features.get("memoryUsagePercent"));
        assertEquals(3600.0, features.get("uptimeSeconds"));
        assertEquals(140.0, features.get("processCount"));
    }
}
