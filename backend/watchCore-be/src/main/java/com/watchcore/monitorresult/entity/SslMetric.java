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
@Table(name = "ssl_metrics")
public class SslMetric {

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

    @Column(name = "valid")
    private Boolean valid;

    @Column(name = "trusted")
    private Boolean trusted;

    @Column(name = "hostname_valid")
    private Boolean hostnameValid;

    @Column(name = "valid_from")
    private LocalDateTime validFrom;

    @Column(name = "valid_until")
    private LocalDateTime validUntil;

    @Column(name = "days_remaining")
    private Long daysRemaining;

    @Column(name = "issuer", length = 1000)
    private String issuer;

    @Column(name = "subject", length = 1000)
    private String subject;

    @Column(name = "serial_number", length = 200)
    private String serialNumber;

    @Column(name = "protocol", length = 50)
    private String protocol;

    @Column(name = "cipher_suite", length = 150)
    private String cipherSuite;

    @Column(name = "error_type", length = 100)
    private String errorType;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
