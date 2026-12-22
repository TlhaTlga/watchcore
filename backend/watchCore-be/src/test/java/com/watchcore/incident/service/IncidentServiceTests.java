package com.watchcore.incident.service;

import com.watchcore.fingerprint.entity.MonitorFingerprint;
import com.watchcore.incident.entity.IncidentEvent;
import com.watchcore.incident.entity.MonitorIncident;
import com.watchcore.incident.enums.IncidentEventType;
import com.watchcore.incident.enums.IncidentStatus;
import com.watchcore.incident.enums.IncidentType;
import com.watchcore.incident.repository.IncidentEventRepository;
import com.watchcore.incident.repository.MonitorIncidentRepository;
import com.watchcore.monitor.entity.Monitor;
import com.watchcore.monitor.enums.MonitorStatus;
import com.watchcore.monitor.enums.MonitorType;
import com.watchcore.monitor.repository.MonitorRepository;
import com.watchcore.monitorresult.entity.MonitorResult;
import com.watchcore.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;

@ExtendWith(MockitoExtension.class)
class IncidentServiceTests {

    @Mock
    private MonitorIncidentRepository incidentRepository;

    @Mock
    private IncidentEventRepository eventRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private MonitorRepository monitorRepository;

    private IncidentService incidentService;

    @BeforeEach
    void setUp() {
        incidentService = new IncidentService(
                incidentRepository,
                eventRepository,
                new IncidentClassifier(),
                new IncidentCorrelationKeyFactory(),
                userRepository,
                monitorRepository
        );
        when(eventRepository.existsByMonitorResultId(any()))
                .thenReturn(false);
    }

    @Test
    void opensIncidentForFirstAnomaly() {
        Monitor monitor = monitor();
        MonitorResult result = result(
                monitor,
                MonitorStatus.DOWN,
                0
        );
        MonitorFingerprint fingerprint = fingerprint(
                result,
                true,
                10.0,
                "a",
                List.of("STATUS_DOWN")
        );

        when(incidentRepository
                .findFirstByMonitorIdAndStatusOrderByStartedAtDesc(
                        monitor.getId(),
                        IncidentStatus.OPEN
                )).thenReturn(Optional.empty());
        when(incidentRepository.saveAndFlush(any()))
                .thenAnswer(invocation -> {
                    MonitorIncident incident = invocation.getArgument(0);
                    incident.setId(UUID.randomUUID());
                    return incident;
                });

        MonitorIncident incident = incidentService.handleResult(
                result,
                fingerprint
        );

        assertNotNull(incident);
        assertEquals(IncidentStatus.OPEN, incident.getStatus());
        assertEquals(1, incident.getOccurrenceCount());
        assertEquals(
                IncidentType.AVAILABILITY,
                incident.getIncidentType()
        );
        verify(eventRepository).save(
                org.mockito.ArgumentMatchers.argThat(
                        event -> event.getEventType()
                                == IncidentEventType.OPENED
                )
        );
    }

    @Test
    void appendsOccurrenceWithoutOpeningSecondIncident() {
        Monitor monitor = monitor();
        MonitorResult openingResult = result(
                monitor,
                MonitorStatus.DEGRADED,
                0
        );
        MonitorIncident incident = openIncident(
                monitor,
                openingResult
        );
        MonitorResult repeatedResult = result(
                monitor,
                MonitorStatus.DOWN,
                1
        );
        MonitorFingerprint fingerprint = fingerprint(
                repeatedResult,
                true,
                10.0,
                "b",
                List.of("STATUS_DOWN")
        );

        when(incidentRepository
                .findFirstByMonitorIdAndStatusOrderByStartedAtDesc(
                        monitor.getId(),
                        IncidentStatus.OPEN
                )).thenReturn(Optional.of(incident));

        MonitorIncident result = incidentService.handleResult(
                repeatedResult,
                fingerprint
        );

        assertEquals(2, result.getOccurrenceCount());
        assertEquals(
                com.watchcore.alert.enums.AlertSeverity.CRITICAL,
                result.getSeverity()
        );
        assertEquals(repeatedResult, result.getLatestResult());
        verify(incidentRepository).save(incident);
        verify(eventRepository).save(
                org.mockito.ArgumentMatchers.argThat(
                        event -> event.getEventType()
                                == IncidentEventType.OCCURRENCE
                )
        );
    }

    @Test
    void resolvesOpenIncidentAfterHealthyResult() {
        Monitor monitor = monitor();
        MonitorResult openingResult = result(
                monitor,
                MonitorStatus.DOWN,
                0
        );
        MonitorIncident incident = openIncident(
                monitor,
                openingResult
        );
        MonitorResult healthyResult = result(
                monitor,
                MonitorStatus.UP,
                1
        );
        MonitorFingerprint fingerprint = fingerprint(
                healthyResult,
                false,
                0.2,
                "c",
                List.of()
        );

        when(incidentRepository
                .findFirstByMonitorIdAndStatusOrderByStartedAtDesc(
                        monitor.getId(),
                        IncidentStatus.OPEN
                )).thenReturn(Optional.of(incident));

        MonitorIncident result = incidentService.handleResult(
                healthyResult,
                fingerprint
        );

        assertEquals(IncidentStatus.RESOLVED, result.getStatus());
        assertNotNull(result.getResolvedAt());
        assertEquals(healthyResult, result.getLatestResult());
        ArgumentCaptor<IncidentEvent> eventCaptor =
                ArgumentCaptor.forClass(IncidentEvent.class);
        verify(eventRepository).save(eventCaptor.capture());
        assertEquals(
                IncidentEventType.RESOLVED,
                eventCaptor.getValue().getEventType()
        );
    }

    private Monitor monitor() {
        return Monitor.builder()
                .id(UUID.randomUUID())
                .monitorType(MonitorType.HTTP)
                .build();
    }

    private MonitorResult result(
            Monitor monitor,
            MonitorStatus status,
            int seconds
    ) {
        return MonitorResult.builder()
                .id(UUID.randomUUID())
                .monitor(monitor)
                .status(status)
                .checkedAt(LocalDateTime.now().plusSeconds(seconds))
                .build();
    }

    private MonitorFingerprint fingerprint(
            MonitorResult result,
            boolean anomalous,
            double anomalyScore,
            String hashSeed,
            List<String> reasons
    ) {
        return MonitorFingerprint.builder()
                .monitorResult(result)
                .fingerprintHash(hashSeed.repeat(64))
                .baselineReady(true)
                .baselineSampleSize(30)
                .anomalyScore(anomalyScore)
                .anomalous(anomalous)
                .reasons(reasons)
                .build();
    }

    private MonitorIncident openIncident(
            Monitor monitor,
            MonitorResult openingResult
    ) {
        return MonitorIncident.builder()
                .id(UUID.randomUUID())
                .monitor(monitor)
                .openingResult(openingResult)
                .latestResult(openingResult)
                .incidentType(IncidentType.PERFORMANCE)
                .severity(
                        com.watchcore.alert.enums.AlertSeverity.HIGH
                )
                .status(IncidentStatus.OPEN)
                .openingCorrelationKey("d".repeat(64))
                .latestCorrelationKey("d".repeat(64))
                .openingFingerprintHash("e".repeat(64))
                .latestFingerprintHash("e".repeat(64))
                .occurrenceCount(1)
                .summary("Anomali")
                .reasons(List.of("STATUS_DEGRADED"))
                .acknowledged(false)
                .startedAt(LocalDateTime.now())
                .lastSeenAt(LocalDateTime.now())
                .build();
    }
}
