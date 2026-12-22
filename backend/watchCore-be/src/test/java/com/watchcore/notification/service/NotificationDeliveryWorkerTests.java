package com.watchcore.notification.service;

import com.watchcore.alert.entity.Alert;
import com.watchcore.monitor.entity.Monitor;
import com.watchcore.notification.entity.NotificationLog;
import com.watchcore.notification.enums.NotificationType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationDeliveryWorkerTests {

    @Mock
    private NotificationQueueService queueService;

    @Mock
    private EmailService emailService;

    @Test
    void marksSuccessfulEmailAsSent() {
        NotificationLog notification = notification(NotificationType.ALERT_OPENED);
        when(queueService.claimDueBatch()).thenReturn(List.of(notification));

        new NotificationDeliveryWorker(queueService, emailService)
                .deliverDueNotifications();

        verify(emailService).sendAlertOpenedEmail(
                notification.getRecipient(),
                notification.getAlert()
        );
        verify(queueService).markSent(notification.getId());
    }

    @Test
    void delegatesFailedEmailToRetryStateMachine() {
        NotificationLog notification = notification(NotificationType.ALERT_RESOLVED);
        IllegalStateException failure = new IllegalStateException("SMTP unavailable");
        when(queueService.claimDueBatch()).thenReturn(List.of(notification));
        doThrow(failure).when(emailService).sendAlertResolvedEmail(
                notification.getRecipient(),
                notification.getAlert()
        );

        new NotificationDeliveryWorker(queueService, emailService)
                .deliverDueNotifications();

        verify(queueService).markFailed(notification.getId(), failure);
    }

    private NotificationLog notification(NotificationType type) {
        Monitor monitor = Monitor.builder()
                .id(UUID.randomUUID())
                .name("API")
                .build();
        Alert alert = Alert.builder()
                .id(UUID.randomUUID())
                .monitor(monitor)
                .build();

        return NotificationLog.builder()
                .id(UUID.randomUUID())
                .alert(alert)
                .notificationType(type)
                .recipient("ops@example.com")
                .attemptCount(1)
                .build();
    }
}
