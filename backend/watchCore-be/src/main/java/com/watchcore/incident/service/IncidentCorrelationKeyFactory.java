package com.watchcore.incident.service;

import com.watchcore.fingerprint.entity.MonitorFingerprint;
import com.watchcore.incident.enums.IncidentType;
import com.watchcore.monitorresult.entity.MonitorResult;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

@Component
public class IncidentCorrelationKeyFactory {

    public String create(
            MonitorResult result,
            MonitorFingerprint fingerprint,
            IncidentType incidentType
    ) {
        String canonicalValue = result.getMonitor().getMonitorType()
                + "|"
                + incidentType
                + "|"
                + fingerprint.getReasons().stream()
                        .sorted()
                        .reduce(
                                "",
                                (left, right) -> left + "|" + right
                        );

        try {
            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(
                    digest.digest(
                            canonicalValue.getBytes(StandardCharsets.UTF_8)
                    )
            );
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "Incident korelasyonu için SHA-256 kullanılamıyor.",
                    exception
            );
        }
    }
}
