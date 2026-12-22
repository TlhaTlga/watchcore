


//monitor_fingerprints tablosunu temsil eden entity sınıfı.
// izlenen sistemin performans parmak izini izleyen ve yapay zeka istatistiksel modelin çıkardığı anomali skorlarını dbde saklar
package com.watchcore.fingerprint.entity;

import com.watchcore.monitorresult.entity.MonitorResult;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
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
import java.util.Map;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "monitor_fingerprints")
public class MonitorFingerprint {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "monitor_result_id",
            nullable = false,
            unique = true
    )
    private MonitorResult monitorResult;

    @Column(name = "fingerprint_hash", nullable = false, length = 64)
    private String fingerprintHash;

    @Column(name = "baseline_ready", nullable = false)
    private Boolean baselineReady;

    @Column(name = "baseline_sample_size", nullable = false)
    private Integer baselineSampleSize;

    @Column(name = "anomaly_score", nullable = false)
    private Double anomalyScore;

    @Column(name = "anomalous", nullable = false)
    private Boolean anomalous;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "features", nullable = false, columnDefinition = "jsonb")
    private Map<String, Double> features;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(
            name = "baseline_medians",
            nullable = false,
            columnDefinition = "jsonb"
    )
    private Map<String, Double> baselineMedians;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(
            name = "deviation_scores",
            nullable = false,
            columnDefinition = "jsonb"
    )
    private Map<String, Double> deviationScores;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "reasons", nullable = false, columnDefinition = "jsonb")
    private List<String> reasons;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
