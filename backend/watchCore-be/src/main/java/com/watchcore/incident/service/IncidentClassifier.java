package com.watchcore.incident.service;

import com.watchcore.fingerprint.entity.MonitorFingerprint;
import com.watchcore.incident.enums.IncidentType;
import com.watchcore.monitor.enums.MonitorStatus;
import com.watchcore.monitorresult.entity.MonitorResult;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;

@Component
public class IncidentClassifier {

    public IncidentType classify(
            MonitorResult result,
            MonitorFingerprint fingerprint
    ) {
        List<String> signals = fingerprint.getReasons().stream()
                .map(value -> value.toUpperCase(Locale.ROOT))
                .toList();
        String errorType = result.getErrorType() == null
                ? ""
                : result.getErrorType().toUpperCase(Locale.ROOT);

        if (containsAny(signals, errorType,
                "SSL", "TLS", "CERTIFICATE")) {
            return IncidentType.SSL;
        }

        if (containsAny(signals, errorType,
                "CPU", "MEMORY", "DISK", "LOAD_AVERAGE",
                "PROCESS_COUNT", "RESOURCE")) {
            return IncidentType.RESOURCE;
        }

        if (containsAny(signals, errorType,
                "PING", "PACKET_LOSS", "JITTER", "TCP",
                "DNS", "CONNECT", "NETWORK", "HOST")) {
            return IncidentType.NETWORK;
        }

        if (containsAny(signals, errorType,
                "RESPONSE_TIME", "RESPONSE_SIZE", "LATENCY")) {
            return IncidentType.PERFORMANCE;
        }

        if (result.getStatus() == MonitorStatus.DOWN) {
            return IncidentType.AVAILABILITY;
        }

        if (result.getStatus() == MonitorStatus.DEGRADED) {
            return IncidentType.PERFORMANCE;
        }

        return IncidentType.UNKNOWN;
    }

    private boolean containsAny(
            List<String> signals,
            String errorType,
            String... candidates
    ) {
        for (String candidate : candidates) {
            if (errorType.contains(candidate)
                    || signals.stream().anyMatch(
                            signal -> signal.contains(candidate)
                    )) {
                return true;
            }
        }

        return false;
    }
}
