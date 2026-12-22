package com.watchcore.monitorresult.entity;

import com.watchcore.aianalysis.entity.AiAnalysis;
import com.watchcore.monitor.entity.Monitor;
import com.watchcore.monitor.enums.MonitorStatus;
import com.watchcore.fingerprint.entity.MonitorFingerprint;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "monitor_results")
public class MonitorResult {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "monitor_id", nullable = false)
    private Monitor monitor;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private MonitorStatus status;

    @Column(name = "status_code")
    private Integer statusCode;

    @Column(name = "response_time")
    private Long responseTime;

    @Column(name = "response_size")
    private Long responseSize;

    @Column(name = "ssl_valid")
    private Boolean sslValid;

    @Column(name = "ssl_expire_date")
    private LocalDateTime sslExpireDate;

    @Column(name = "dns_lookup_time")
    private Long dnsLookupTime;

    @Column(name = "error_type", length = 100)
    private String errorType;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @OneToOne(
            mappedBy = "monitorResult",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.EAGER
    )
    private PingMetric pingMetric;

    @OneToOne(
            mappedBy = "monitorResult",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.EAGER
    )
    private ServerReachabilityMetric serverReachabilityMetric;

    @OneToOne(
            mappedBy = "monitorResult",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.EAGER
    )
    private ServerMetric serverMetric;

    @OneToOne(
            mappedBy = "monitorResult",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.EAGER
    )
    private SslMetric sslMetric;

    @OneToOne(
            mappedBy = "monitorResult",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.EAGER
    )
    private MonitorFingerprint fingerprint;

    @OneToOne(
            mappedBy = "monitorResult",
            cascade = CascadeType.ALL,
            orphanRemoval = true,
            fetch = FetchType.EAGER
    )
    private AiAnalysis aiAnalysis;

    @CreationTimestamp
    @Column(name = "checked_at", nullable = false, updatable = false)
    private LocalDateTime checkedAt;
}
