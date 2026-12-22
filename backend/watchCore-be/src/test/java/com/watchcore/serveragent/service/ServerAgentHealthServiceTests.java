package com.watchcore.serveragent.service;

import com.watchcore.monitor.entity.Monitor;
import com.watchcore.monitor.enums.MonitorStatus;
import com.watchcore.monitor.enums.MonitorType;
import com.watchcore.monitorcheck.model.MonitorCheckOutcome;
import com.watchcore.serveragent.entity.ServerAgentCredential;
import com.watchcore.serveragent.repository.ServerAgentCredentialRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ServerAgentHealthServiceTests {

    @Mock
    private ServerAgentCredentialRepository credentialRepository;

    private ServerAgentHealthService healthService;

    private Monitor monitor;

    @BeforeEach
    void setUp() {
        healthService = new ServerAgentHealthService(
                credentialRepository
        );
        monitor = Monitor.builder()
                .id(UUID.randomUUID())
                .monitorType(MonitorType.SERVER)
                .checkInterval(60)
                .build();
    }

    @Test
    void marksReachableServerDegradedWhenHeartbeatIsStale() {
        ServerAgentCredential credential =
                ServerAgentCredential.builder()
                        .monitor(monitor)
                        .lastSeenAt(LocalDateTime.now().minusMinutes(5))
                        .lastStatus(MonitorStatus.UP)
                        .build();
        when(credentialRepository.findByMonitorId(monitor.getId()))
                .thenReturn(Optional.of(credential));

        MonitorCheckOutcome outcome =
                healthService.mergeWithReachability(
                        monitor,
                        upOutcome()
                );

        assertEquals(MonitorStatus.DEGRADED, outcome.getStatus());
        assertEquals(
                "AGENT_HEARTBEAT_STALE",
                outcome.getErrorType()
        );
    }

    @Test
    void carriesRecentResourceWarningIntoTcpResult() {
        ServerAgentCredential credential =
                ServerAgentCredential.builder()
                        .monitor(monitor)
                        .lastSeenAt(LocalDateTime.now())
                        .lastStatus(MonitorStatus.DEGRADED)
                        .build();
        when(credentialRepository.findByMonitorId(monitor.getId()))
                .thenReturn(Optional.of(credential));

        MonitorCheckOutcome outcome =
                healthService.mergeWithReachability(
                        monitor,
                        upOutcome()
                );

        assertEquals(MonitorStatus.DEGRADED, outcome.getStatus());
        assertEquals(
                "RESOURCE_THRESHOLD_EXCEEDED",
                outcome.getErrorType()
        );
    }

    @Test
    void preservesTcpDownWithoutConsultingHeartbeat() {
        MonitorCheckOutcome downOutcome =
                MonitorCheckOutcome.builder()
                        .status(MonitorStatus.DOWN)
                        .errorType("CONNECTION_REFUSED")
                        .build();

        MonitorCheckOutcome outcome =
                healthService.mergeWithReachability(
                        monitor,
                        downOutcome
                );

        assertEquals(MonitorStatus.DOWN, outcome.getStatus());
        assertEquals(
                "CONNECTION_REFUSED",
                outcome.getErrorType()
        );
    }

    private MonitorCheckOutcome upOutcome() {
        return MonitorCheckOutcome.builder()
                .status(MonitorStatus.UP)
                .responseTime(20L)
                .build();
    }
}
