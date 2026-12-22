
//bilfirim tercihi, email adresi, alert eşiğiv e timezone bilgisini saklar.




package com.watchcore.usersettings.entity;

import com.watchcore.alert.enums.AlertSeverity;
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
@Table(name = "user_settings")
public class UserSettings {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "email_notifications_enabled", nullable = false)
    private Boolean emailNotificationsEnabled;

    @Column(name = "daily_report_enabled", nullable = false)
    private Boolean dailyReportEnabled;

    @Enumerated(EnumType.STRING)
    @Column(name = "alert_threshold", nullable = false, length = 30)
    private AlertSeverity alertThreshold;

    @Column(name = "notification_email", length = 255)
    private String notificationEmail;

    @Column(name = "timezone", nullable = false, length = 100)
    private String timezone;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    public void prePersist() {
        if (this.emailNotificationsEnabled == null) {
            this.emailNotificationsEnabled = true;
        }

        if (this.dailyReportEnabled == null) {
            this.dailyReportEnabled = false;
        }

        if (this.alertThreshold == null) {
            this.alertThreshold = AlertSeverity.LOW;
        }

        if (this.timezone == null || this.timezone.isBlank()) {
            this.timezone = "Europe/Istanbul";
        }
    }
}