package com.watchcore.notification.service;

import com.watchcore.notification.entity.NotificationLog;
import com.watchcore.notification.enums.NotificationType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "watchcore.notification.delivery",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class NotificationDeliveryWorker {

    private final NotificationQueueService notificationQueueService;
    private final EmailService emailService;

    @Scheduled(
            fixedDelayString = "${watchcore.notification.delivery.poll-interval-ms:10000}"
    )
    public void deliverDueNotifications() {
        int recoveredCount = notificationQueueService.recoverStaleDeliveries();
        if (recoveredCount > 0) {
            log.warn("Recovered stale notification deliveries. count={}", recoveredCount);
        }

        for (NotificationLog notification : notificationQueueService.claimDueBatch()) {
            deliver(notification);
        }
    }

    private void deliver(NotificationLog notification) {
        try {
            if (notification.getNotificationType() == NotificationType.ALERT_RESOLVED) {
                emailService.sendAlertResolvedEmail(
                        notification.getRecipient(),
                        notification.getAlert()
                );
            } else {
                emailService.sendAlertOpenedEmail(
                        notification.getRecipient(),
                        notification.getAlert()
                );
            }

            notificationQueueService.markSent(notification.getId());
        } catch (Exception exception) {
            notificationQueueService.markFailed(notification.getId(), exception);
            log.warn(
                    "Notification delivery failed. notificationId={}, attempt={}, error={}",
                    notification.getId(),
                    notification.getAttemptCount(),
                    exception.getMessage()
            );
        }
    }
}
