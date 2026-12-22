package com.watchcore.incident.entity;

import com.watchcore.incident.enums.IncidentEventType;
import com.watchcore.monitor.enums.MonitorStatus;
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
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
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
@Table(name = "incident_events")
public class IncidentEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "incident_id", nullable = false)
    private MonitorIncident incident;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "monitor_result_id",
            nullable = false,
            unique = true
    )
    private MonitorResult monitorResult;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 20)
    private IncidentEventType eventType;

    @Enumerated(EnumType.STRING)
    @Column(name = "observed_status", nullable = false, length = 20)
    private MonitorStatus observedStatus;

    @Column(name = "fingerprint_hash", nullable = false, length = 64)
    private String fingerprintHash;

    @Column(name = "correlation_key", nullable = false, length = 64)
    private String correlationKey;

    @Column(name = "anomaly_score", nullable = false)
    private Double anomalyScore;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "reasons", nullable = false, columnDefinition = "jsonb")
    private List<String> reasons;

    @CreationTimestamp
    @Column(name = "observed_at", nullable = false, updatable = false)
    private LocalDateTime observedAt;
}
