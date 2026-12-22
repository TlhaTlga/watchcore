package com.watchcore.alert.entity;

import com.watchcore.alert.enums.AlertSeverity;
import com.watchcore.alert.enums.AlertStatus;
import com.watchcore.alert.enums.AlertType;
import com.watchcore.monitor.entity.Monitor;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "alerts")
public class Alert {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "monitor_id", nullable = false)
    private Monitor monitor;

    @Enumerated(EnumType.STRING)
    @Column(name = "alert_type", nullable = false, length = 50)
    private AlertType alertType;

    @Enumerated(EnumType.STRING)
    @Column(name = "severity", nullable = false, length = 30)
    private AlertSeverity severity;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private AlertStatus status;

    @Column(name = "title", nullable = false, length = 255)
    private String title;

    @Column(name = "message", columnDefinition = "TEXT")
    private String message;

    @Column(name = "opened_at", nullable = false)
    private LocalDateTime openedAt;

    @Column(name = "closed_at")
    private LocalDateTime closedAt;

    @Column(name = "acknowledged", nullable = false)
    private Boolean acknowledged;

    @Column(name = "acknowledged_at")
    private LocalDateTime acknowledgedAt;

    @PrePersist
    public void prePersist() {
        if (this.alertType == null) {
            this.alertType = AlertType.MONITOR_DOWN;
        }

        if (this.status == null) {
            this.status = AlertStatus.OPEN;
        }

        if (this.severity == null) {
            this.severity = AlertSeverity.HIGH;
        }

        if (this.openedAt == null) {
            this.openedAt = LocalDateTime.now();
        }

        if (this.acknowledged == null) {
            this.acknowledged = false;
        }
    }
}