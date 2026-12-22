package com.watchcore.incident.dto;

import com.watchcore.incident.enums.IncidentEventType;
import com.watchcore.monitor.enums.MonitorStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Getter
@Builder
public class IncidentEventResponse {

    private UUID id;

    private UUID monitorResultId;

    private IncidentEventType eventType;

    private MonitorStatus observedStatus;

    private String fingerprintHash;

    private String correlationKey;

    private Double anomalyScore;

    private List<String> reasons;

    private LocalDateTime observedAt;
}
