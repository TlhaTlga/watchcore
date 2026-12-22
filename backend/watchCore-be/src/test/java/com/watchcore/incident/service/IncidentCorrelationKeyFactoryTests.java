package com.watchcore.incident.service;

import com.watchcore.fingerprint.entity.MonitorFingerprint;
import com.watchcore.incident.enums.IncidentType;
import com.watchcore.monitor.entity.Monitor;
import com.watchcore.monitor.enums.MonitorType;
import com.watchcore.monitorresult.entity.MonitorResult;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class IncidentCorrelationKeyFactoryTests {

    private final IncidentCorrelationKeyFactory keyFactory =
            new IncidentCorrelationKeyFactory();

    @Test
    void producesStableKeyRegardlessOfReasonOrder() {
        MonitorResult result = MonitorResult.builder()
                .monitor(Monitor.builder()
                        .monitorType(MonitorType.HTTP)
                        .build())
                .build();
        MonitorFingerprint first = MonitorFingerprint.builder()
                .reasons(List.of(
                        "STATUS_DEGRADED",
                        "DEVIATION_RESPONSE_TIME_MS"
                ))
                .build();
        MonitorFingerprint second = MonitorFingerprint.builder()
                .reasons(List.of(
                        "DEVIATION_RESPONSE_TIME_MS",
                        "STATUS_DEGRADED"
                ))
                .build();

        assertEquals(
                keyFactory.create(
                        result,
                        first,
                        IncidentType.PERFORMANCE
                ),
                keyFactory.create(
                        result,
                        second,
                        IncidentType.PERFORMANCE
                )
        );
    }
}
