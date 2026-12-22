package com.watchcore.incident.dto;

import com.watchcore.alert.enums.AlertSeverity;
import com.watchcore.incident.enums.IncidentStatus;
import com.watchcore.incident.enums.IncidentType;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Getter
@Builder
public class IncidentResponse {

    private UUID id;

    private UUID monitorId;

    private String monitorName;

    private UUID openingResultId;

    private UUID latestResultId;

    private IncidentType incidentType;

    private AlertSeverity severity;

    private IncidentStatus status;

    private String openingCorrelationKey;

    private String latestCorrelationKey;

    private String openingFingerprintHash;

    private String latestFingerprintHash;

    private Integer occurrenceCount;

    private String summary;

    private List<String> reasons;

    private Boolean acknowledged;

    private LocalDateTime acknowledgedAt;

    private LocalDateTime startedAt;

    private LocalDateTime lastSeenAt;

    private LocalDateTime resolvedAt;
}
