package com.watchcore.monitor.dto;

import com.watchcore.monitor.enums.MonitorStatus;
import com.watchcore.monitor.enums.MonitorType;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Builder
public class MonitorResponse {

    private UUID id;
    private String name;
    private String description;
    private MonitorType monitorType;
    private String url;
    private String host;
    private Integer port;
    private String requestMethod;
    private Integer expectedStatusCode;
    private Integer timeout;
    private Integer checkInterval;
    private Boolean enabled;
    private MonitorStatus status;
    private LocalDateTime lastCheckedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}