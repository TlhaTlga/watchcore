package com.watchcore.notification.service;

import com.watchcore.notification.config.NotificationDeliveryProperties;
import com.watchcore.notification.entity.NotificationLog;
import com.watchcore.notification.enums.NotificationStatus;
import com.watchcore.notification.repository.NotificationLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class NotificationQueueService {

    private static final int MAX_ERROR_MESSAGE_LENGTH = 2000;

    private final NotificationLogRepository notificationLogRepository;
    private final NotificationDeliveryProperties deliveryProperties;

    @Transactional
    public int recoverStaleDeliveries() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime staleBefore = now.minusSeconds(
                deliveryProperties.getProcessingTimeoutSeconds()
        );

        return notificationLogRepository.recoverStaleProcessing(
                NotificationStatus.PROCESSING,
                NotificationStatus.RETRY_SCHEDULED,
                staleBefore,
                now
        );
    }

    @Transactional
    public List<NotificationLog> claimDueBatch() {
        LocalDateTime now = LocalDateTime.now();
        List<NotificationLog> notifications = notificationLogRepository.findDueForUpdate(
                List.of(
                        NotificationStatus.PENDING,
                        NotificationStatus.RETRY_SCHEDULED
                ),
                now,
                PageRequest.of(0, deliveryProperties.getBatchSize())
        );

        notifications.forEach(notification -> {
            notification.setStatus(NotificationStatus.PROCESSING);
            notification.setAttemptCount(notification.getAttemptCount() + 1);
            notification.setLastAttemptAt(now);
            notification.setErrorMessage(null);
        });

        return notifications;
    }

    @Transactional
    public void markSent(UUID notificationId) {
        NotificationLog notification = notificationLogRepository.findById(notificationId)
                .orElseThrow();

        if (notification.getStatus() != NotificationStatus.PROCESSING) {
            return;
        }

        notification.setStatus(NotificationStatus.SENT);
        notification.setSentAt(LocalDateTime.now());
        notification.setNextAttemptAt(null);
        notification.setErrorMessage(null);
    }

    @Transactional
    public void markFailed(UUID notificationId, Exception exception) {
        NotificationLog notification = notificationLogRepository.findById(notificationId)
                .orElseThrow();

        if (notification.getStatus() != NotificationStatus.PROCESSING) {
            return;
        }

        notification.setErrorMessage(sanitizeErrorMessage(exception));

        if (notification.getAttemptCount() >= notification.getMaxAttempts()) {
            notification.setStatus(NotificationStatus.FAILED);
            notification.setNextAttemptAt(null);
            return;
        }

        notification.setStatus(NotificationStatus.RETRY_SCHEDULED);
        notification.setNextAttemptAt(
                LocalDateTime.now().plusSeconds(calculateRetryDelaySeconds(
                        notification.getAttemptCount()
                ))
        );
    }

    long calculateRetryDelaySeconds(int attemptCount) {
        int exponent = Math.max(0, Math.min(attemptCount - 1, 30));
        long multiplier = 1L << exponent;
        long initialDelay = deliveryProperties.getInitialRetryDelaySeconds();
        long maxDelay = deliveryProperties.getMaxRetryDelaySeconds();

        if (initialDelay > maxDelay / multiplier) {
            return maxDelay;
        }

        return Math.min(initialDelay * multiplier, maxDelay);
    }

    private String sanitizeErrorMessage(Exception exception) {
        String message = exception.getMessage();
        if (message == null || message.isBlank()) {
            message = exception.getClass().getSimpleName();
        }

        return message.length() <= MAX_ERROR_MESSAGE_LENGTH
                ? message
                : message.substring(0, MAX_ERROR_MESSAGE_LENGTH);
    }
}
