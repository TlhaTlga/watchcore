package com.watchcore.incident.service;

import com.watchcore.alert.enums.AlertSeverity;
import com.watchcore.monitor.enums.MonitorStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class IncidentSeverityResolverTests {

    @Test
    void resolvesAndKeepsHighestSeverity() {
        assertEquals(
                AlertSeverity.CRITICAL,
                IncidentSeverityResolver.resolve(
                        MonitorStatus.DOWN,
                        4.0
                )
        );
        assertEquals(
                AlertSeverity.HIGH,
                IncidentSeverityResolver.resolve(
                        MonitorStatus.DEGRADED,
                        5.0
                )
        );
        assertEquals(
                AlertSeverity.CRITICAL,
                IncidentSeverityResolver.highest(
                        AlertSeverity.CRITICAL,
                        AlertSeverity.MEDIUM
                )
        );
    }
}
