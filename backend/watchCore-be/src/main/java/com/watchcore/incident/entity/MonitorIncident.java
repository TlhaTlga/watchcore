package com.watchcore.incident.entity;

import com.watchcore.alert.enums.AlertSeverity;
import com.watchcore.incident.enums.IncidentStatus;
import com.watchcore.incident.enums.IncidentType;
import com.watchcore.monitor.entity.Monitor;
import com.watchcore.monitorresult.entity.MonitorResult;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "monitor_incidents")
public class MonitorIncident {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "monitor_id", nullable = false)
    private Monitor monitor;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "opening_result_id", nullable = false)
    private MonitorResult openingResult;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "latest_result_id", nullable = false)
    private MonitorResult latestResult;

    @Enumerated(EnumType.STRING)
    @Column(name = "incident_type", nullable = false, length = 30)
    private IncidentType incidentType;

    @Enumerated(EnumType.STRING)
    @Column(name = "severity", nullable = false, length = 30)
    private AlertSeverity severity;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private IncidentStatus status;

    @Column(name = "opening_correlation_key", nullable = false, length = 64)
    private String openingCorrelationKey;

    @Column(name = "latest_correlation_key", nullable = false, length = 64)
    private String latestCorrelationKey;

    @Column(name = "opening_fingerprint_hash", nullable = false, length = 64)
    private String openingFingerprintHash;

    @Column(name = "latest_fingerprint_hash", nullable = false, length = 64)
    private String latestFingerprintHash;

    @Column(name = "occurrence_count", nullable = false)
    private Integer occurrenceCount;

    @Column(name = "summary", nullable = false, length = 500)
    private String summary;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "reasons", nullable = false, columnDefinition = "jsonb")
    private List<String> reasons;

    @Column(name = "acknowledged", nullable = false)
    private Boolean acknowledged;

    @Column(name = "acknowledged_at")
    private LocalDateTime acknowledgedAt;

    @Column(name = "started_at", nullable = false)
    private LocalDateTime startedAt;

    @Column(name = "last_seen_at", nullable = false)
    private LocalDateTime lastSeenAt;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    public void prePersist() {
        if (status == null) {
            status = IncidentStatus.OPEN;
        }

        if (severity == null) {
            severity = AlertSeverity.LOW;
        }

        if (occurrenceCount == null) {
            occurrenceCount = 1;
        }

        if (acknowledged == null) {
            acknowledged = false;
        }

        if (startedAt == null) {
            startedAt = LocalDateTime.now();
        }

        if (lastSeenAt == null) {
            lastSeenAt = startedAt;
        }
    }
}
