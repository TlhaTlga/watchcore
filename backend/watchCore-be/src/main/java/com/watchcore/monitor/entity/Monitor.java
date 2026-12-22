package com.watchcore.monitor.entity;

import com.watchcore.monitor.enums.MonitorStatus;
import com.watchcore.monitor.enums.MonitorType;
import com.watchcore.user.entity.User;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "monitors")
public class Monitor {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;//bir kullanıcının  birden çok monitörü olmasını sağlar

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "monitor_type", nullable = false, length = 30)
    private MonitorType monitorType;

    @Column(name = "url", length = 500)
    private String url;

    @Column(name = "host", length = 255)
    private String host;

    @Column(name = "port")
    private Integer port;

    @Column(name = "request_method", length = 10)
    private String requestMethod;

    @Column(name = "expected_status_code")
    private Integer expectedStatusCode;

    @Column(name = "timeout")
    private Integer timeout;

    @Column(name = "check_interval", nullable = false)
    private Integer checkInterval;

    @Column(name = "enabled")
    private Boolean enabled;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 20)
    private MonitorStatus status;

    @Column(name = "last_checked_at")
    private LocalDateTime lastCheckedAt;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    public void prePersist() {
        if (this.requestMethod == null) {
            this.requestMethod = "GET";
        }

        if (this.expectedStatusCode == null) {
            this.expectedStatusCode = 200;
        }

        if (this.timeout == null) {
            this.timeout = 5000;
        }

        if (this.enabled == null) {
            this.enabled = true;
        }

        if (this.status == null) {
            this.status = MonitorStatus.UNKNOWN;
        }
    }
}