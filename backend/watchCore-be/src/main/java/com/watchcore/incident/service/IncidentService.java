package com.watchcore.incident.service;

import com.watchcore.alert.enums.AlertSeverity;
import com.watchcore.common.exception.BadRequestException;
import com.watchcore.common.exception.MonitorNotFoundException;
import com.watchcore.common.exception.UserNotFoundException;
import com.watchcore.fingerprint.entity.MonitorFingerprint;
import com.watchcore.incident.entity.IncidentEvent;
import com.watchcore.incident.entity.MonitorIncident;
import com.watchcore.incident.dto.IncidentEventResponse;
import com.watchcore.incident.dto.IncidentResponse;
import com.watchcore.incident.enums.IncidentEventType;
import com.watchcore.incident.enums.IncidentStatus;
import com.watchcore.incident.enums.IncidentType;
import com.watchcore.incident.repository.IncidentEventRepository;
import com.watchcore.incident.repository.MonitorIncidentRepository;
import com.watchcore.monitor.entity.Monitor;
import com.watchcore.monitor.enums.MonitorStatus;
import com.watchcore.monitor.repository.MonitorRepository;
import com.watchcore.monitorresult.entity.MonitorResult;
import com.watchcore.user.entity.User;
import com.watchcore.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class IncidentService {

    private final MonitorIncidentRepository incidentRepository;

    private final IncidentEventRepository eventRepository;

    private final IncidentClassifier incidentClassifier;

    private final IncidentCorrelationKeyFactory correlationKeyFactory;

    private final UserRepository userRepository;

    private final MonitorRepository monitorRepository;

    public MonitorIncident handleResult(
            MonitorResult result,
            MonitorFingerprint fingerprint
    ) {
        if (fingerprint == null
                || eventRepository.existsByMonitorResultId(result.getId())) {
            return null;
        }

        Monitor monitor = result.getMonitor();
        MonitorIncident openIncident = incidentRepository
                .findFirstByMonitorIdAndStatusOrderByStartedAtDesc(
                        monitor.getId(),
                        IncidentStatus.OPEN
                )
                .orElse(null);

        if (Boolean.TRUE.equals(fingerprint.getAnomalous())) {
            if (openIncident == null) {
                return openIncident(result, fingerprint);
            }

            appendOccurrence(openIncident, result, fingerprint);
            return openIncident;
        }

        if (openIncident != null
                && result.getStatus() == MonitorStatus.UP) {
            resolveIncident(openIncident, result, fingerprint);
            return openIncident;
        }

        return null;
    }

    @Transactional(readOnly = true)
    public List<IncidentResponse> getCurrentUserIncidents(
            String userEmail
    ) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(UserNotFoundException::new);
        return incidentRepository
                .findByMonitorUserIdOrderByStartedAtDesc(user.getId())
                .stream()
                .map(this::mapIncident)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<IncidentResponse> getMonitorIncidents(
            String userEmail,
            UUID monitorId
    ) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(UserNotFoundException::new);
        Monitor monitor = monitorRepository.findByIdAndUserId(
                        monitorId,
                        user.getId()
                )
                .orElseThrow(MonitorNotFoundException::new);
        return incidentRepository
                .findByMonitorIdOrderByStartedAtDesc(monitor.getId())
                .stream()
                .map(this::mapIncident)
                .toList();
    }

    @Transactional(readOnly = true)
    public IncidentResponse getIncident(
            String userEmail,
            UUID incidentId
    ) {
        return mapIncident(findOwnedIncident(userEmail, incidentId));
    }

    @Transactional
    public IncidentResponse acknowledgeIncident(
            String userEmail,
            UUID incidentId
    ) {
        MonitorIncident incident = findOwnedIncident(
                userEmail,
                incidentId
        );

        if (!Boolean.TRUE.equals(incident.getAcknowledged())) {
            incident.setAcknowledged(true);
            incident.setAcknowledgedAt(LocalDateTime.now());
        }

        return mapIncident(incidentRepository.save(incident));
    }

    @Transactional(readOnly = true)
    public List<IncidentEventResponse> getIncidentEvents(
            String userEmail,
            UUID incidentId
    ) {
        MonitorIncident incident = findOwnedIncident(
                userEmail,
                incidentId
        );
        return eventRepository.findByIncidentIdOrderByObservedAtAsc(
                incident.getId()
        ).stream()
                .map(this::mapEvent)
                .toList();
    }

    private MonitorIncident openIncident(
            MonitorResult result,
            MonitorFingerprint fingerprint
    ) {
        IncidentType incidentType = incidentClassifier.classify(
                result,
                fingerprint
        );
        String correlationKey = correlationKeyFactory.create(
                result,
                fingerprint,
                incidentType
        );
        LocalDateTime observedAt = observedAt(result);
        MonitorIncident incident = MonitorIncident.builder()
                .monitor(result.getMonitor())
                .openingResult(result)
                .latestResult(result)
                .incidentType(incidentType)
                .severity(IncidentSeverityResolver.resolve(
                        result.getStatus(),
                        fingerprint.getAnomalyScore()
                ))
                .status(IncidentStatus.OPEN)
                .openingCorrelationKey(correlationKey)
                .latestCorrelationKey(correlationKey)
                .openingFingerprintHash(
                        fingerprint.getFingerprintHash()
                )
                .latestFingerprintHash(
                        fingerprint.getFingerprintHash()
                )
                .occurrenceCount(1)
                .summary(summary(incidentType, result.getStatus()))
                .reasons(fingerprint.getReasons())
                .acknowledged(false)
                .startedAt(observedAt)
                .lastSeenAt(observedAt)
                .build();

        try {
            MonitorIncident savedIncident =
                    incidentRepository.saveAndFlush(incident);
            saveEvent(
                    savedIncident,
                    result,
                    fingerprint,
                    correlationKey,
                    IncidentEventType.OPENED
            );
            return savedIncident;
        } catch (DataIntegrityViolationException exception) {
            MonitorIncident concurrentIncident = incidentRepository
                    .findFirstByMonitorIdAndStatusOrderByStartedAtDesc(
                            result.getMonitor().getId(),
                            IncidentStatus.OPEN
                    )
                    .orElse(null);

            if (concurrentIncident != null
                    && !eventRepository.existsByMonitorResultId(
                            result.getId()
                    )) {
                appendOccurrence(
                        concurrentIncident,
                        result,
                        fingerprint
                );
            }

            return concurrentIncident;
        }
    }

    private void appendOccurrence(
            MonitorIncident incident,
            MonitorResult result,
            MonitorFingerprint fingerprint
    ) {
        IncidentType incidentType = incidentClassifier.classify(
                result,
                fingerprint
        );
        String correlationKey = correlationKeyFactory.create(
                result,
                fingerprint,
                incidentType
        );
        AlertSeverity candidateSeverity =
                IncidentSeverityResolver.resolve(
                        result.getStatus(),
                        fingerprint.getAnomalyScore()
                );

        incident.setLatestResult(result);
        incident.setLatestCorrelationKey(correlationKey);
        incident.setLatestFingerprintHash(
                fingerprint.getFingerprintHash()
        );
        incident.setOccurrenceCount(incident.getOccurrenceCount() + 1);
        incident.setLastSeenAt(observedAt(result));
        incident.setSeverity(IncidentSeverityResolver.highest(
                incident.getSeverity(),
                candidateSeverity
        ));
        incident.setSummary(summary(
                incidentType,
                result.getStatus()
        ));
        incident.setReasons(mergeReasons(
                incident.getReasons(),
                fingerprint.getReasons()
        ));
        incidentRepository.save(incident);
        saveEvent(
                incident,
                result,
                fingerprint,
                correlationKey,
                IncidentEventType.OCCURRENCE
        );
    }

    private void resolveIncident(
            MonitorIncident incident,
            MonitorResult result,
            MonitorFingerprint fingerprint
    ) {
        IncidentType incidentType = incidentClassifier.classify(
                result,
                fingerprint
        );
        String correlationKey = correlationKeyFactory.create(
                result,
                fingerprint,
                incidentType
        );
        LocalDateTime resolvedAt = observedAt(result);

        incident.setLatestResult(result);
        incident.setLatestCorrelationKey(correlationKey);
        incident.setLatestFingerprintHash(
                fingerprint.getFingerprintHash()
        );
        incident.setStatus(IncidentStatus.RESOLVED);
        incident.setLastSeenAt(resolvedAt);
        incident.setResolvedAt(resolvedAt);
        incident.setSummary("Monitor sağlıklı duruma döndü.");
        incidentRepository.save(incident);
        saveEvent(
                incident,
                result,
                fingerprint,
                correlationKey,
                IncidentEventType.RESOLVED
        );
    }

    private void saveEvent(
            MonitorIncident incident,
            MonitorResult result,
            MonitorFingerprint fingerprint,
            String correlationKey,
            IncidentEventType eventType
    ) {
        IncidentEvent event = IncidentEvent.builder()
                .incident(incident)
                .monitorResult(result)
                .eventType(eventType)
                .observedStatus(result.getStatus())
                .fingerprintHash(fingerprint.getFingerprintHash())
                .correlationKey(correlationKey)
                .anomalyScore(fingerprint.getAnomalyScore())
                .reasons(fingerprint.getReasons())
                .build();
        eventRepository.save(event);
    }

    private List<String> mergeReasons(
            List<String> currentReasons,
            List<String> newReasons
    ) {
        LinkedHashSet<String> merged =
                new LinkedHashSet<>(currentReasons);
        merged.addAll(newReasons);
        return List.copyOf(merged);
    }

    private LocalDateTime observedAt(MonitorResult result) {
        return result.getCheckedAt() == null
                ? LocalDateTime.now()
                : result.getCheckedAt();
    }

    private String summary(
            IncidentType incidentType,
            MonitorStatus status
    ) {
        return switch (incidentType) {
            case SSL -> "SSL/TLS güvenliği anomalisi tespit edildi.";
            case RESOURCE -> "Sunucu kaynak kullanımı anomalisi tespit edildi.";
            case NETWORK -> "Ağ erişimi veya bağlantı anomalisi tespit edildi.";
            case PERFORMANCE -> "Performans davranışında anomali tespit edildi.";
            case AVAILABILITY -> "Servis erişilebilirlik problemi tespit edildi.";
            case UNKNOWN -> status == MonitorStatus.DOWN
                    ? "Servis kullanılamıyor."
                    : "Normal davranıştan sapma tespit edildi.";
        };
    }

    private MonitorIncident findOwnedIncident(
            String userEmail,
            UUID incidentId
    ) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(UserNotFoundException::new);
        return incidentRepository
                .findByIdAndMonitorUserId(incidentId, user.getId())
                .orElseThrow(() -> new BadRequestException(
                        "Incident bulunamadı veya bu kullanıcıya ait değil."
                ));
    }

    private IncidentResponse mapIncident(
            MonitorIncident incident
    ) {
        return IncidentResponse.builder()
                .id(incident.getId())
                .monitorId(incident.getMonitor().getId())
                .monitorName(incident.getMonitor().getName())
                .openingResultId(incident.getOpeningResult().getId())
                .latestResultId(incident.getLatestResult().getId())
                .incidentType(incident.getIncidentType())
                .severity(incident.getSeverity())
                .status(incident.getStatus())
                .openingCorrelationKey(
                        incident.getOpeningCorrelationKey()
                )
                .latestCorrelationKey(
                        incident.getLatestCorrelationKey()
                )
                .openingFingerprintHash(
                        incident.getOpeningFingerprintHash()
                )
                .latestFingerprintHash(
                        incident.getLatestFingerprintHash()
                )
                .occurrenceCount(incident.getOccurrenceCount())
                .summary(incident.getSummary())
                .reasons(incident.getReasons())
                .acknowledged(incident.getAcknowledged())
                .acknowledgedAt(incident.getAcknowledgedAt())
                .startedAt(incident.getStartedAt())
                .lastSeenAt(incident.getLastSeenAt())
                .resolvedAt(incident.getResolvedAt())
                .build();
    }

    private IncidentEventResponse mapEvent(IncidentEvent event) {
        return IncidentEventResponse.builder()
                .id(event.getId())
                .monitorResultId(event.getMonitorResult().getId())
                .eventType(event.getEventType())
                .observedStatus(event.getObservedStatus())
                .fingerprintHash(event.getFingerprintHash())
                .correlationKey(event.getCorrelationKey())
                .anomalyScore(event.getAnomalyScore())
                .reasons(event.getReasons())
                .observedAt(event.getObservedAt())
                .build();
    }
}
