package com.watchcore.notification.service;

import com.watchcore.alert.entity.Alert;
import com.watchcore.alert.repository.AlertRepository;
import com.watchcore.common.exception.BadRequestException;
import com.watchcore.common.exception.UserNotFoundException;
import com.watchcore.notification.dto.NotificationLogResponse;
import com.watchcore.notification.entity.NotificationLog;
import com.watchcore.notification.repository.NotificationLogRepository;
import com.watchcore.user.entity.User;
import com.watchcore.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class NotificationLogService {

    private final NotificationLogRepository notificationLogRepository;
    private final AlertRepository alertRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<NotificationLogResponse> getCurrentUserNotificationLogs(String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(UserNotFoundException::new);

        return notificationLogRepository.findByAlertMonitorUserIdOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<NotificationLogResponse> getAlertNotificationLogs(String userEmail, UUID alertId) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(UserNotFoundException::new);

        Alert alert = alertRepository.findByIdAndMonitorUserId(alertId, user.getId())
                .orElseThrow(() -> new BadRequestException("Alert bulunamadı veya bu kullanıcıya ait değil."));

        return notificationLogRepository.findByAlertIdOrderByCreatedAtDesc(alert.getId())
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    private NotificationLogResponse mapToResponse(NotificationLog notificationLog) {
        return NotificationLogResponse.builder()
                .id(notificationLog.getId())
                .alertId(notificationLog.getAlert().getId())
                .monitorId(notificationLog.getAlert().getMonitor().getId())
                .monitorName(notificationLog.getAlert().getMonitor().getName())
                .channel(notificationLog.getChannel())
                .notificationType(notificationLog.getNotificationType())
                .recipient(notificationLog.getRecipient())
                .status(notificationLog.getStatus())
                .errorMessage(notificationLog.getErrorMessage())
                .attemptCount(notificationLog.getAttemptCount())
                .maxAttempts(notificationLog.getMaxAttempts())
                .nextAttemptAt(notificationLog.getNextAttemptAt())
                .lastAttemptAt(notificationLog.getLastAttemptAt())
                .createdAt(notificationLog.getCreatedAt())
                .sentAt(notificationLog.getSentAt())
                .build();
    }
}
