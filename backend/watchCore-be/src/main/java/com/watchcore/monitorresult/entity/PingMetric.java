package com.watchcore.monitorresult.entity;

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

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "ping_metrics")
public class PingMetric {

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

    @Column(name = "resolved_ip", length = 45)
    private String resolvedIp;

    @Column(name = "packets_sent")
    private Integer packetsSent;

    @Column(name = "packets_received")
    private Integer packetsReceived;

    @Column(name = "packet_loss_percent")
    private Double packetLossPercent;

    @Column(name = "min_rtt")
    private Double minRtt;

    @Column(name = "avg_rtt")
    private Double avgRtt;

    @Column(name = "max_rtt")
    private Double maxRtt;

    @Column(name = "jitter")
    private Double jitter;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
