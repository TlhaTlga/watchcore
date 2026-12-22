package com.watchcore.notification.service;

import com.watchcore.alert.entity.Alert;
import com.watchcore.notification.config.NotificationDeliveryProperties;
import com.watchcore.notification.entity.NotificationLog;
import com.watchcore.notification.enums.NotificationChannel;
import com.watchcore.notification.enums.NotificationStatus;
import com.watchcore.notification.enums.NotificationType;
import com.watchcore.notification.repository.NotificationLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private static final Duration OPEN_ALERT_REMINDER_INTERVAL = Duration.ofDays(1);

    private final NotificationLogRepository notificationLogRepository;
    private final NotificationDeliveryProperties deliveryProperties;

    @Transactional
    public void sendAlertOpenedNotification(Alert alert, String recipient) {
        enqueue(alert, recipient, NotificationType.ALERT_OPENED);
    }

    @Transactional
    public void sendAlertResolvedNotification(Alert alert, String recipient) {
        enqueue(alert, recipient, NotificationType.ALERT_RESOLVED);
    }

    @Transactional
    public void sendOpenAlertReminderIfDue(Alert alert, String recipient) {
        if (!isOpenAlertReminderDue(alert)) {
            return;
        }

        enqueue(alert, recipient, NotificationType.ALERT_REMINDER);
    }

    private boolean isOpenAlertReminderDue(Alert alert) {
        LocalDateTime reminderThreshold = LocalDateTime.now().minus(OPEN_ALERT_REMINDER_INTERVAL);

        return notificationLogRepository
                .findFirstByAlertIdAndNotificationTypeOrderByCreatedAtDesc(
                        alert.getId(),
                        NotificationType.ALERT_REMINDER
                )
                .map(NotificationLog::getCreatedAt)
                .filter(createdAt -> createdAt != null && createdAt.isAfter(reminderThreshold))
                .isEmpty();
    }

    private void enqueue(
            Alert alert,
            String recipient,
            NotificationType notificationType
    ) {
        String deduplicationKey = buildDeduplicationKey(alert, notificationType);
        if (notificationLogRepository.existsByDeduplicationKey(deduplicationKey)) {
            return;
        }

        LocalDateTime now = LocalDateTime.now();
        NotificationLog notificationLog = NotificationLog.builder()
                .alert(alert)
                .channel(NotificationChannel.EMAIL)
                .notificationType(notificationType)
                .recipient(recipient)
                .status(NotificationStatus.PENDING)
                .attemptCount(0)
                .maxAttempts(deliveryProperties.getMaxAttempts())
                .nextAttemptAt(now)
                .deduplicationKey(deduplicationKey)
                .createdAt(now)
                .build();

        notificationLogRepository.save(notificationLog);
    }

    private String buildDeduplicationKey(Alert alert, NotificationType notificationType) {
        String suffix = notificationType == NotificationType.ALERT_REMINDER
                ? ":" + LocalDate.now()
                : "";

        return NotificationChannel.EMAIL
                + ":" + notificationType
                + ":" + alert.getId()
                + suffix;
    }
}
