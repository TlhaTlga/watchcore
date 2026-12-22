package com.watchcore.notification.service;

import com.watchcore.notification.config.NotificationDeliveryProperties;
import com.watchcore.notification.entity.NotificationLog;
import com.watchcore.notification.enums.NotificationStatus;
import com.watchcore.notification.repository.NotificationLogRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationQueueServiceTests {

    @Mock
    private NotificationLogRepository notificationLogRepository;

    private NotificationQueueService queueService;

    @BeforeEach
    void setUp() {
        NotificationDeliveryProperties properties = new NotificationDeliveryProperties();
        properties.setInitialRetryDelaySeconds(30);
        properties.setMaxRetryDelaySeconds(300);
        queueService = new NotificationQueueService(
                notificationLogRepository,
                properties
        );
    }

    @Test
    void schedulesRetryWithExponentialBackoff() {
        NotificationLog notification = processingNotification(2, 5);
        when(notificationLogRepository.findById(notification.getId()))
                .thenReturn(Optional.of(notification));

        queueService.markFailed(
                notification.getId(),
                new IllegalStateException("SMTP unavailable")
        );

        assertEquals(NotificationStatus.RETRY_SCHEDULED, notification.getStatus());
        assertEquals("SMTP unavailable", notification.getErrorMessage());
        assertNotNull(notification.getNextAttemptAt());
        assertEquals(60, queueService.calculateRetryDelaySeconds(2));
        assertEquals(300, queueService.calculateRetryDelaySeconds(8));
    }

    @Test
    void movesExhaustedDeliveryToFailedState() {
        NotificationLog notification = processingNotification(5, 5);
        when(notificationLogRepository.findById(notification.getId()))
                .thenReturn(Optional.of(notification));

        queueService.markFailed(
                notification.getId(),
                new IllegalStateException("SMTP unavailable")
        );

        assertEquals(NotificationStatus.FAILED, notification.getStatus());
        assertNull(notification.getNextAttemptAt());
    }

    @Test
    void marksSuccessfulDeliveryAsSent() {
        NotificationLog notification = processingNotification(1, 5);
        when(notificationLogRepository.findById(notification.getId()))
                .thenReturn(Optional.of(notification));

        queueService.markSent(notification.getId());

        assertEquals(NotificationStatus.SENT, notification.getStatus());
        assertNotNull(notification.getSentAt());
        assertNull(notification.getNextAttemptAt());
    }

    private NotificationLog processingNotification(int attemptCount, int maxAttempts) {
        return NotificationLog.builder()
                .id(UUID.randomUUID())
                .status(NotificationStatus.PROCESSING)
                .attemptCount(attemptCount)
                .maxAttempts(maxAttempts)
                .lastAttemptAt(LocalDateTime.now())
                .build();
    }
}
