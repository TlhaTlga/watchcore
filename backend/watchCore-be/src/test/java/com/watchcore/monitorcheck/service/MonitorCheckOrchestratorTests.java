package com.watchcore.monitorcheck.service;

import com.watchcore.aianalysis.service.AiAnalysisService;
import com.watchcore.alert.service.AlertService;
import com.watchcore.fingerprint.service.MonitorFingerprintService;
import com.watchcore.incident.service.IncidentService;
import com.watchcore.monitor.entity.Monitor;
import com.watchcore.monitor.enums.MonitorStatus;
import com.watchcore.monitor.enums.MonitorType;
import com.watchcore.monitor.repository.MonitorRepository;
import com.watchcore.monitorcheck.checker.MonitorChecker;
import com.watchcore.monitorcheck.checker.MonitorCheckerRegistry;
import com.watchcore.monitorcheck.model.MonitorCheckOutcome;
import com.watchcore.monitorcheck.model.PingMetricsData;
import com.watchcore.monitorcheck.model.ServerReachabilityData;
import com.watchcore.monitorcheck.model.ServerMetricsData;
import com.watchcore.monitorcheck.model.SslInspectionData;
import com.watchcore.monitorresult.dto.MonitorCheckResponse;
import com.watchcore.monitorresult.entity.MonitorResult;
import com.watchcore.monitorresult.repository.MonitorResultRepository;
import com.watchcore.screenshot.enums.ScreenshotStatus;
import com.watchcore.screenshot.service.MonitorScreenshotService;
import com.watchcore.serveragent.service.ServerAgentHealthService;
import com.watchcore.user.entity.User;
import com.watchcore.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MonitorCheckOrchestratorTests {

    @Mock
    private UserRepository userRepository;

    @Mock
    private MonitorRepository monitorRepository;

    @Mock
    private MonitorResultRepository monitorResultRepository;

    @Mock
    private MonitorCheckerRegistry monitorCheckerRegistry;

    @Mock
    private MonitorChecker monitorChecker;

    @Mock
    private AlertService alertService;

    @Mock
    private MonitorScreenshotService monitorScreenshotService;

    @Mock
    private ServerAgentHealthService serverAgentHealthService;

    @Mock
    private MonitorFingerprintService monitorFingerprintService;

    @Mock
    private AiAnalysisService aiAnalysisService;

    @Mock
    private IncidentService incidentService;

    private MonitorCheckOrchestrator orchestrator;

    @BeforeEach
    void setUp() {
        orchestrator = new MonitorCheckOrchestrator(
                userRepository,
                monitorRepository,
                monitorResultRepository,
                monitorCheckerRegistry,
                alertService,
                monitorScreenshotService,
                serverAgentHealthService,
                monitorFingerprintService,
                aiAnalysisService,
                incidentService
        );
        lenient().when(serverAgentHealthService.mergeWithReachability(
                any(Monitor.class),
                any(MonitorCheckOutcome.class)
        )).thenAnswer(invocation -> invocation.getArgument(1));
    }

    @Test
    void persistsOutcomeAndRequestsScreenshotForSuccessfulManualHttpCheck() {
        UUID userId = UUID.randomUUID();
        UUID monitorId = UUID.randomUUID();
        User user = User.builder().id(userId).build();
        Monitor monitor = createHttpMonitor(monitorId);
        MonitorCheckOutcome outcome = successfulOutcome();

        when(userRepository.findByEmail("owner@example.com"))
                .thenReturn(Optional.of(user));
        when(monitorRepository.findByIdAndUserId(monitorId, userId))
                .thenReturn(Optional.of(monitor));
        when(monitorCheckerRegistry.getChecker(MonitorType.HTTP))
                .thenReturn(monitorChecker);
        when(monitorChecker.check(monitor)).thenReturn(outcome);
        when(monitorResultRepository.save(any(MonitorResult.class)))
                .thenAnswer(invocation -> {
                    MonitorResult result = invocation.getArgument(0);
                    result.setId(UUID.randomUUID());
                    result.setCheckedAt(LocalDateTime.now());
                    return result;
                });
        when(monitorScreenshotService.requestCapture(
                any(MonitorResult.class),
                any(String.class)
        )).thenReturn(ScreenshotStatus.PROCESSING);

        MonitorCheckResponse response = orchestrator.checkMonitor(
                "owner@example.com",
                monitorId
        );

        ArgumentCaptor<MonitorResult> resultCaptor =
                ArgumentCaptor.forClass(MonitorResult.class);
        verify(monitorResultRepository).save(resultCaptor.capture());
        verify(alertService).handleMonitorCheckResult(
                monitor,
                resultCaptor.getValue(),
                MonitorStatus.UNKNOWN
        );
        verify(monitorScreenshotService).requestCapture(
                resultCaptor.getValue(),
                monitor.getUrl()
        );

        assertEquals(MonitorStatus.UP, monitor.getStatus());
        assertNotNull(monitor.getLastCheckedAt());
        assertEquals(MonitorStatus.UP, response.getStatus());
        assertEquals(ScreenshotStatus.PROCESSING, response.getScreenshotStatus());
        assertNotNull(resultCaptor.getValue().getSslMetric());
        assertNotNull(response.getSslMetrics());
    }

    @Test
    void doesNotRequestScreenshotForScheduledCheck() {
        Monitor monitor = createHttpMonitor(UUID.randomUUID());

        when(monitorCheckerRegistry.getChecker(MonitorType.HTTP))
                .thenReturn(monitorChecker);
        when(monitorChecker.check(monitor)).thenReturn(successfulOutcome());
        when(monitorResultRepository.save(any(MonitorResult.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        orchestrator.checkMonitorInternal(monitor);

        verify(monitorScreenshotService, never()).requestCapture(
                any(MonitorResult.class),
                any(String.class)
        );
    }

    @Test
    void persistsPingMetricsWithoutRequestingScreenshot() {
        UUID userId = UUID.randomUUID();
        UUID monitorId = UUID.randomUUID();
        User user = User.builder().id(userId).build();
        Monitor monitor = Monitor.builder()
                .id(monitorId)
                .name("Cloudflare DNS")
                .monitorType(MonitorType.PING)
                .host("1.1.1.1")
                .timeout(5000)
                .status(MonitorStatus.UNKNOWN)
                .build();
        MonitorCheckOutcome outcome = MonitorCheckOutcome.builder()
                .status(MonitorStatus.UP)
                .responseTime(18L)
                .dnsLookupTime(2L)
                .pingMetrics(PingMetricsData.builder()
                        .resolvedIp("1.1.1.1")
                        .packetsSent(4)
                        .packetsReceived(4)
                        .packetLossPercent(0.0)
                        .minRtt(16.2)
                        .avgRtt(18.1)
                        .maxRtt(20.4)
                        .jitter(1.4)
                        .build())
                .build();

        when(userRepository.findByEmail("owner@example.com"))
                .thenReturn(Optional.of(user));
        when(monitorRepository.findByIdAndUserId(monitorId, userId))
                .thenReturn(Optional.of(monitor));
        when(monitorCheckerRegistry.getChecker(MonitorType.PING))
                .thenReturn(monitorChecker);
        when(monitorChecker.check(monitor)).thenReturn(outcome);
        when(monitorResultRepository.save(any(MonitorResult.class)))
                .thenAnswer(invocation -> {
                    MonitorResult result = invocation.getArgument(0);
                    result.setId(UUID.randomUUID());
                    result.setCheckedAt(LocalDateTime.now());
                    return result;
                });

        MonitorCheckResponse response = orchestrator.checkMonitor(
                "owner@example.com",
                monitorId
        );

        ArgumentCaptor<MonitorResult> resultCaptor =
                ArgumentCaptor.forClass(MonitorResult.class);
        verify(monitorResultRepository).save(resultCaptor.capture());
        verify(monitorScreenshotService, never()).requestCapture(
                any(MonitorResult.class),
                any(String.class)
        );

        assertNotNull(resultCaptor.getValue().getPingMetric());
        assertEquals(
                18.1,
                resultCaptor.getValue().getPingMetric().getAvgRtt()
        );
        assertNotNull(response.getPingMetrics());
        assertEquals(
                "1.1.1.1",
                response.getPingMetrics().getResolvedIp()
        );
    }

    @Test
    void persistsServerReachabilityWithoutRequestingScreenshot() {
        UUID userId = UUID.randomUUID();
        UUID monitorId = UUID.randomUUID();
        User user = User.builder().id(userId).build();
        Monitor monitor = Monitor.builder()
                .id(monitorId)
                .name("Production Server")
                .monitorType(MonitorType.SERVER)
                .host("10.0.0.20")
                .port(443)
                .timeout(5000)
                .status(MonitorStatus.UNKNOWN)
                .build();
        MonitorCheckOutcome outcome = MonitorCheckOutcome.builder()
                .status(MonitorStatus.UP)
                .responseTime(24L)
                .dnsLookupTime(1L)
                .serverReachability(
                        ServerReachabilityData.builder()
                                .resolvedIp("10.0.0.20")
                                .port(443)
                                .connectionTime(24L)
                                .build()
                )
                .build();

        when(userRepository.findByEmail("owner@example.com"))
                .thenReturn(Optional.of(user));
        when(monitorRepository.findByIdAndUserId(monitorId, userId))
                .thenReturn(Optional.of(monitor));
        when(monitorCheckerRegistry.getChecker(MonitorType.SERVER))
                .thenReturn(monitorChecker);
        when(monitorChecker.check(monitor)).thenReturn(outcome);
        when(monitorResultRepository.save(any(MonitorResult.class)))
                .thenAnswer(invocation -> {
                    MonitorResult result = invocation.getArgument(0);
                    result.setId(UUID.randomUUID());
                    result.setCheckedAt(LocalDateTime.now());
                    return result;
                });

        MonitorCheckResponse response = orchestrator.checkMonitor(
                "owner@example.com",
                monitorId
        );

        ArgumentCaptor<MonitorResult> resultCaptor =
                ArgumentCaptor.forClass(MonitorResult.class);
        verify(monitorResultRepository).save(resultCaptor.capture());
        verify(monitorScreenshotService, never()).requestCapture(
                any(MonitorResult.class),
                any(String.class)
        );

        assertNotNull(
                resultCaptor.getValue().getServerReachabilityMetric()
        );
        assertEquals(
                443,
                resultCaptor.getValue()
                        .getServerReachabilityMetric()
                        .getPort()
        );
        assertNotNull(response.getServerReachability());
        assertEquals(
                24L,
                response.getServerReachability().getConnectionTime()
        );
    }

    @Test
    void persistsMetricsReportedByServerAgent() {
        Monitor monitor = Monitor.builder()
                .id(UUID.randomUUID())
                .name("Production Server")
                .monitorType(MonitorType.SERVER)
                .enabled(true)
                .status(MonitorStatus.UP)
                .build();
        MonitorCheckOutcome outcome = MonitorCheckOutcome.builder()
                .status(MonitorStatus.DEGRADED)
                .errorType("RESOURCE_THRESHOLD_EXCEEDED")
                .serverMetrics(ServerMetricsData.builder()
                        .cpuUsage(new BigDecimal("92.4"))
                        .memoryUsage(new BigDecimal("71.2"))
                        .diskUsage(new BigDecimal("54.0"))
                        .networkIn(1000L)
                        .networkOut(2000L)
                        .uptime(7200L)
                        .loadAverage(new BigDecimal("2.15"))
                        .processCount(150)
                        .build())
                .build();
        when(monitorResultRepository.save(any(MonitorResult.class)))
                .thenAnswer(invocation -> {
                    MonitorResult result = invocation.getArgument(0);
                    result.setId(UUID.randomUUID());
                    result.setCheckedAt(LocalDateTime.now());
                    return result;
                });

        MonitorCheckResponse response = orchestrator.recordAgentCheck(
                monitor,
                outcome
        );

        ArgumentCaptor<MonitorResult> resultCaptor =
                ArgumentCaptor.forClass(MonitorResult.class);
        verify(monitorResultRepository).save(resultCaptor.capture());

        assertNotNull(resultCaptor.getValue().getServerMetric());
        assertEquals(
                new BigDecimal("92.4"),
                resultCaptor.getValue()
                        .getServerMetric()
                        .getCpuUsage()
        );
        assertNotNull(response.getServerMetrics());
        assertEquals(
                MonitorStatus.DEGRADED,
                response.getStatus()
        );
    }

    private Monitor createHttpMonitor(UUID monitorId) {
        return Monitor.builder()
                .id(monitorId)
                .name("Example")
                .monitorType(MonitorType.HTTP)
                .url("https://example.com")
                .expectedStatusCode(200)
                .timeout(5000)
                .status(MonitorStatus.UNKNOWN)
                .build();
    }

    private MonitorCheckOutcome successfulOutcome() {
        return MonitorCheckOutcome.builder()
                .status(MonitorStatus.UP)
                .statusCode(200)
                .responseTime(120L)
                .responseSize(512L)
                .sslValid(true)
                .sslExpireDate(LocalDateTime.now().plusDays(90))
                .sslInspection(SslInspectionData.builder()
                        .valid(true)
                        .trusted(true)
                        .hostnameValid(true)
                        .validFrom(LocalDateTime.now().minusDays(10))
                        .validUntil(LocalDateTime.now().plusDays(90))
                        .daysRemaining(90L)
                        .issuer("CN=WatchCore Test CA")
                        .subject("CN=example.com")
                        .serialNumber("abc123")
                        .protocol("TLSv1.3")
                        .cipherSuite("TLS_AES_256_GCM_SHA384")
                        .build())
                .build();
    }
}
