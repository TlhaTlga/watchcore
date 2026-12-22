package com.watchcore.notification.service;

import com.watchcore.alert.entity.Alert;
import com.watchcore.notification.config.NotificationDeliveryProperties;
import com.watchcore.notification.entity.NotificationLog;
import com.watchcore.notification.enums.NotificationStatus;
import com.watchcore.notification.enums.NotificationType;
import com.watchcore.notification.repository.NotificationLogRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTests {

    @Mock
    private NotificationLogRepository notificationLogRepository;

    private NotificationService notificationService;

    @BeforeEach
    void setUp() {
        NotificationDeliveryProperties properties = new NotificationDeliveryProperties();
        properties.setMaxAttempts(4);
        notificationService = new NotificationService(
                notificationLogRepository,
                properties
        );
    }

    @Test
    void enqueuesAlertWithoutSendingSynchronously() {
        Alert alert = Alert.builder().id(UUID.randomUUID()).build();
        when(notificationLogRepository.existsByDeduplicationKey(anyString()))
                .thenReturn(false);

        notificationService.sendAlertOpenedNotification(alert, "ops@example.com");

        ArgumentCaptor<NotificationLog> captor = ArgumentCaptor.forClass(
                NotificationLog.class
        );
        verify(notificationLogRepository).save(captor.capture());
        NotificationLog queued = captor.getValue();

        assertEquals(NotificationStatus.PENDING, queued.getStatus());
        assertEquals(NotificationType.ALERT_OPENED, queued.getNotificationType());
        assertEquals(0, queued.getAttemptCount());
        assertEquals(4, queued.getMaxAttempts());
        assertNotNull(queued.getNextAttemptAt());
        assertNotNull(queued.getDeduplicationKey());
    }

    @Test
    void doesNotQueueDuplicateAlertNotification() {
        Alert alert = Alert.builder().id(UUID.randomUUID()).build();
        when(notificationLogRepository.existsByDeduplicationKey(anyString()))
                .thenReturn(true);

        notificationService.sendAlertOpenedNotification(alert, "ops@example.com");

        verify(notificationLogRepository, never()).save(
                org.mockito.ArgumentMatchers.any()
        );
    }
}
