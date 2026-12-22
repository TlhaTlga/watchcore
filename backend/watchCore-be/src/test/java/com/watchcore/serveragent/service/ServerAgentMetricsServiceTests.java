package com.watchcore.serveragent.service;

import com.watchcore.common.exception.AgentAuthenticationException;
import com.watchcore.monitor.entity.Monitor;
import com.watchcore.monitor.enums.MonitorStatus;
import com.watchcore.monitor.enums.MonitorType;
import com.watchcore.monitorcheck.model.MonitorCheckOutcome;
import com.watchcore.monitorcheck.service.MonitorCheckOrchestrator;
import com.watchcore.monitorresult.dto.MonitorCheckResponse;
import com.watchcore.serveragent.dto.AgentMetricsRequest;
import com.watchcore.serveragent.entity.ServerAgentCredential;
import com.watchcore.serveragent.repository.ServerAgentCredentialRepository;
import com.watchcore.serveragent.security.AgentTokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ServerAgentMetricsServiceTests {

    @Mock
    private ServerAgentCredentialRepository credentialRepository;

    @Mock
    private AgentTokenService agentTokenService;

    @Mock
    private MonitorCheckOrchestrator monitorCheckOrchestrator;

    private ServerAgentMetricsService metricsService;

    @BeforeEach
    void setUp() {
        metricsService = new ServerAgentMetricsService(
                credentialRepository,
                agentTokenService,
                monitorCheckOrchestrator
        );
    }

    @Test
    void recordsHealthyMetricsAsUp() {
        ServerAgentCredential credential = createCredential();
        AgentMetricsRequest request = createRequest(
                "35.2",
                "62.5",
                "48.0"
        );
        prepareCredential(credential);
        when(monitorCheckOrchestrator.recordAgentCheck(
                any(Monitor.class),
                any(MonitorCheckOutcome.class)
        )).thenReturn(MonitorCheckResponse.builder()
                .status(MonitorStatus.UP)
                .build());

        MonitorCheckResponse response = metricsService.ingest(
                "wc_agent_token",
                request
        );

        ArgumentCaptor<MonitorCheckOutcome> outcomeCaptor =
                ArgumentCaptor.forClass(MonitorCheckOutcome.class);
        verify(monitorCheckOrchestrator).recordAgentCheck(
                any(Monitor.class),
                outcomeCaptor.capture()
        );

        assertEquals(MonitorStatus.UP, response.getStatus());
        assertEquals(
                MonitorStatus.UP,
                outcomeCaptor.getValue().getStatus()
        );
        assertEquals(
                new BigDecimal("35.2"),
                outcomeCaptor.getValue()
                        .getServerMetrics()
                        .getCpuUsage()
        );
        assertNotNull(credential.getLastSeenAt());
        assertEquals(MonitorStatus.UP, credential.getLastStatus());
    }

    @Test
    void recordsHighResourceUsageAsDegraded() {
        ServerAgentCredential credential = createCredential();
        AgentMetricsRequest request = createRequest(
                "94.0",
                "91.0",
                "70.0"
        );
        prepareCredential(credential);
        when(monitorCheckOrchestrator.recordAgentCheck(
                any(Monitor.class),
                any(MonitorCheckOutcome.class)
        )).thenAnswer(invocation -> {
            MonitorCheckOutcome outcome = invocation.getArgument(1);
            return MonitorCheckResponse.builder()
                    .status(outcome.getStatus())
                    .errorType(outcome.getErrorType())
                    .errorMessage(outcome.getErrorMessage())
                    .build();
        });

        MonitorCheckResponse response = metricsService.ingest(
                "wc_agent_token",
                request
        );

        assertEquals(MonitorStatus.DEGRADED, response.getStatus());
        assertEquals(
                "RESOURCE_THRESHOLD_EXCEEDED",
                response.getErrorType()
        );
        assertEquals(MonitorStatus.DEGRADED, credential.getLastStatus());
    }

    @Test
    void rejectsUnknownAgentToken() {
        when(agentTokenService.hash("invalid")).thenReturn("hash");
        when(credentialRepository.findByTokenHash("hash"))
                .thenReturn(Optional.empty());

        assertThrows(
                AgentAuthenticationException.class,
                () -> metricsService.ingest(
                        "invalid",
                        createRequest("10", "20", "30")
                )
        );
    }

    @Test
    void doesNotOverrideLastKnownTcpDownState() {
        ServerAgentCredential credential = createCredential();
        credential.getMonitor().setStatus(MonitorStatus.DOWN);
        prepareCredential(credential);
        when(monitorCheckOrchestrator.recordAgentCheck(
                any(Monitor.class),
                any(MonitorCheckOutcome.class)
        )).thenAnswer(invocation -> {
            MonitorCheckOutcome outcome = invocation.getArgument(1);
            return MonitorCheckResponse.builder()
                    .status(outcome.getStatus())
                    .errorType(outcome.getErrorType())
                    .build();
        });

        MonitorCheckResponse response = metricsService.ingest(
                "wc_agent_token",
                createRequest("20", "30", "40")
        );

        assertEquals(MonitorStatus.DOWN, response.getStatus());
        assertEquals("TCP_RECHECK_REQUIRED", response.getErrorType());
        assertEquals(MonitorStatus.UP, credential.getLastStatus());
    }

    private void prepareCredential(
            ServerAgentCredential credential
    ) {
        when(agentTokenService.hash("wc_agent_token"))
                .thenReturn("hash");
        when(credentialRepository.findByTokenHash("hash"))
                .thenReturn(Optional.of(credential));
    }

    private ServerAgentCredential createCredential() {
        Monitor monitor = Monitor.builder()
                .id(UUID.randomUUID())
                .monitorType(MonitorType.SERVER)
                .enabled(true)
                .status(MonitorStatus.UNKNOWN)
                .build();

        return ServerAgentCredential.builder()
                .monitor(monitor)
                .tokenHash("hash")
                .build();
    }

    private AgentMetricsRequest createRequest(
            String cpu,
            String memory,
            String disk
    ) {
        AgentMetricsRequest request = new AgentMetricsRequest();
        request.setCpuUsage(new BigDecimal(cpu));
        request.setMemoryUsage(new BigDecimal(memory));
        request.setDiskUsage(new BigDecimal(disk));
        request.setNetworkIn(1000L);
        request.setNetworkOut(2000L);
        request.setUptime(3600L);
        request.setLoadAverage(new BigDecimal("1.25"));
        request.setProcessCount(120);
        return request;
    }
}
