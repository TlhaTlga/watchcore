package com.watchcore.notification.dto;

import com.watchcore.notification.enums.NotificationChannel;
import com.watchcore.notification.enums.NotificationStatus;
import com.watchcore.notification.enums.NotificationType;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Builder
public class NotificationLogResponse {

    private UUID id;
    private UUID alertId;
    private UUID monitorId;
    private String monitorName;
    private NotificationChannel channel;
    private NotificationType notificationType;
    private String recipient;
    private NotificationStatus status;
    private String errorMessage;
    private Integer attemptCount;
    private Integer maxAttempts;
    private LocalDateTime nextAttemptAt;
    private LocalDateTime lastAttemptAt;
    private LocalDateTime createdAt;
    private LocalDateTime sentAt;
}
