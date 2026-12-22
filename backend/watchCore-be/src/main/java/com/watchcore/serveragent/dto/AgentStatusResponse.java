package com.watchcore.serveragent.dto;

import com.watchcore.monitor.enums.MonitorStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Builder
public class AgentStatusResponse {

    private UUID monitorId;

    private boolean configured;

    private LocalDateTime lastSeenAt;

    private MonitorStatus lastStatus;
}
