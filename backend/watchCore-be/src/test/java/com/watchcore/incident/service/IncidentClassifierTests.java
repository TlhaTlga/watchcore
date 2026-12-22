package com.watchcore.incident.service;

import com.watchcore.fingerprint.entity.MonitorFingerprint;
import com.watchcore.incident.enums.IncidentType;
import com.watchcore.monitor.enums.MonitorStatus;
import com.watchcore.monitorresult.entity.MonitorResult;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class IncidentClassifierTests {

    private final IncidentClassifier classifier =
            new IncidentClassifier();

    @Test
    void prioritizesSslAndResourceSignals() {
        assertEquals(
                IncidentType.SSL,
                classifier.classify(
                        result(
                                MonitorStatus.DOWN,
                                "SSL_EXPIRED"
                        ),
                        fingerprint(List.of("STATUS_DOWN"))
                )
        );
        assertEquals(
                IncidentType.RESOURCE,
                classifier.classify(
                        result(
                                MonitorStatus.DEGRADED,
                                "RESOURCE_THRESHOLD_EXCEEDED"
                        ),
                        fingerprint(List.of(
                                "DEVIATION_CPU_USAGE_PERCENT"
                        ))
                )
        );
    }

    @Test
    void separatesNetworkAndPerformanceSignals() {
        assertEquals(
                IncidentType.NETWORK,
                classifier.classify(
                        result(MonitorStatus.DEGRADED, null),
                        fingerprint(List.of(
                                "DEVIATION_PING_PACKET_LOSS_PERCENT"
                        ))
                )
        );
        assertEquals(
                IncidentType.PERFORMANCE,
                classifier.classify(
                        result(MonitorStatus.DEGRADED, null),
                        fingerprint(List.of(
                                "DEVIATION_RESPONSE_TIME_MS"
                        ))
                )
        );
    }

    private MonitorResult result(
            MonitorStatus status,
            String errorType
    ) {
        return MonitorResult.builder()
                .status(status)
                .errorType(errorType)
                .build();
    }

    private MonitorFingerprint fingerprint(List<String> reasons) {
        return MonitorFingerprint.builder()
                .reasons(reasons)
                .build();
    }
}
