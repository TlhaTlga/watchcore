package com.watchcore.alert.dto;

import com.watchcore.alert.enums.AlertSeverity;
import com.watchcore.alert.enums.AlertStatus;
import com.watchcore.alert.enums.AlertType;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Builder
public class AlertResponse {

    private UUID id;
    private UUID monitorId;
    private String monitorName;
    private AlertType alertType;
    private AlertSeverity severity;
    private AlertStatus status;
    private String title;
    private String message;
    private LocalDateTime openedAt;
    private LocalDateTime closedAt;
    private Boolean acknowledged;
    private LocalDateTime acknowledgedAt;
}