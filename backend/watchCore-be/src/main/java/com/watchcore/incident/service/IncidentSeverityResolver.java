package com.watchcore.incident.service;

import com.watchcore.alert.enums.AlertSeverity;
import com.watchcore.monitor.enums.MonitorStatus;

public final class IncidentSeverityResolver {

    private IncidentSeverityResolver() {
    }

    public static AlertSeverity resolve(
            MonitorStatus status,
            double anomalyScore
    ) {
        if (status == MonitorStatus.DOWN) {
            return AlertSeverity.CRITICAL;
        }

        if (status == MonitorStatus.DEGRADED || anomalyScore >= 7.0) {
            return AlertSeverity.HIGH;
        }

        if (anomalyScore >= 5.0) {
            return AlertSeverity.MEDIUM;
        }

        return AlertSeverity.LOW;
    }

    public static AlertSeverity highest(
            AlertSeverity current,
            AlertSeverity candidate
    ) {
        return rank(candidate) > rank(current)
                ? candidate
                : current;
    }

    private static int rank(AlertSeverity severity) {
        if (severity == null) {
            return 0;
        }

        return switch (severity) {
            case LOW -> 1;
            case MEDIUM -> 2;
            case HIGH -> 3;
            case CRITICAL -> 4;
        };
    }
}
