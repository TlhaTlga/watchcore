package com.watchcore.alert.service;

import com.watchcore.alert.dto.AlertResponse;
import com.watchcore.alert.entity.Alert;
import com.watchcore.alert.enums.AlertSeverity;
import com.watchcore.alert.enums.AlertStatus;
import com.watchcore.alert.enums.AlertType;
import com.watchcore.alert.repository.AlertRepository;
import com.watchcore.common.exception.BadRequestException;
import com.watchcore.common.exception.MonitorNotFoundException;
import com.watchcore.common.exception.UserNotFoundException;
import com.watchcore.monitor.entity.Monitor;
import com.watchcore.monitor.enums.MonitorStatus;
import com.watchcore.monitor.repository.MonitorRepository;
import com.watchcore.monitorresult.entity.MonitorResult;
import com.watchcore.notification.service.NotificationService;
import com.watchcore.user.entity.User;
import com.watchcore.user.repository.UserRepository;
import com.watchcore.usersettings.entity.UserSettings;
import com.watchcore.usersettings.repository.UserSettingsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AlertService {

    private final AlertRepository alertRepository;
    private final UserRepository userRepository;
    private final MonitorRepository monitorRepository;
    private final NotificationService notificationService;
    private final UserSettingsRepository userSettingsRepository;

    @Transactional
    public void handleMonitorCheckResult(
            Monitor monitor,
            MonitorResult result,
            MonitorStatus previousStatus
    ) {
        Monitor managedMonitor = monitorRepository.findById(monitor.getId())
                .orElseThrow(MonitorNotFoundException::new);

        MonitorStatus currentStatus = result.getStatus();

        if (currentStatus == MonitorStatus.DOWN) {
            openAlertIfNeeded(managedMonitor, result);
        }

        if (previousStatus == MonitorStatus.DOWN
                && currentStatus != MonitorStatus.DOWN) {
            resolveOpenAlertIfExists(managedMonitor);
        }

        handleSslAlertState(managedMonitor, result);
    }

    @Transactional(readOnly = true)
    public List<AlertResponse> getCurrentUserAlerts(String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(UserNotFoundException::new);

        return alertRepository.findByMonitorUserIdOrderByOpenedAtDesc(user.getId())
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AlertResponse> getMonitorAlerts(String userEmail, UUID monitorId) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(UserNotFoundException::new);

        Monitor monitor = monitorRepository.findByIdAndUserId(monitorId, user.getId())
                .orElseThrow(MonitorNotFoundException::new);

        return alertRepository.findByMonitorIdOrderByOpenedAtDesc(monitor.getId())
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional
    public AlertResponse acknowledgeAlert(String userEmail, UUID alertId) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(UserNotFoundException::new);

        Alert alert = alertRepository.findByIdAndMonitorUserId(alertId, user.getId())
                .orElseThrow(() -> new BadRequestException("Alert bulunamadı veya bu kullanıcıya ait değil."));

        if (Boolean.TRUE.equals(alert.getAcknowledged())) {
            return mapToResponse(alert);
        }

        alert.setAcknowledged(true);
        alert.setAcknowledgedAt(LocalDateTime.now());

        Alert savedAlert = alertRepository.save(alert);

        return mapToResponse(savedAlert);
    }

    private void openAlertIfNeeded(Monitor monitor, MonitorResult result) {
        var existingOpenAlert = alertRepository
                .findFirstByMonitorIdAndAlertTypeAndStatusOrderByOpenedAtDesc(
                        monitor.getId(),
                        AlertType.MONITOR_DOWN,
                        AlertStatus.OPEN
                );

        if (existingOpenAlert.isPresent()) {
            sendOpenAlertReminderIfDue(monitor, existingOpenAlert.get());
            return;
        }

        Alert alert = Alert.builder()
                .monitor(monitor)
                .alertType(AlertType.MONITOR_DOWN)
                .severity(AlertSeverity.HIGH)
                .status(AlertStatus.OPEN)
                .title(monitor.getName() + " DOWN")
                .message(buildDownAlertMessage(result))
                .openedAt(LocalDateTime.now())
                .acknowledged(false)
                .build();

        Alert savedAlert;

        try {
            savedAlert = alertRepository.saveAndFlush(alert);
        } catch (DataIntegrityViolationException exception) {
            return;
        }

        if (!shouldSendEmailNotification(monitor, savedAlert)) {
            return;
        }

        String recipient = resolveNotificationRecipient(monitor);

        notificationService.sendAlertOpenedNotification(savedAlert, recipient);
    }

    private void resolveOpenAlertIfExists(Monitor monitor) {
        alertRepository
                .findFirstByMonitorIdAndAlertTypeAndStatusOrderByOpenedAtDesc(
                        monitor.getId(),
                        AlertType.MONITOR_DOWN,
                        AlertStatus.OPEN
                )
                .ifPresent(alert -> {
                    alert.setStatus(AlertStatus.RESOLVED);
                    alert.setClosedAt(LocalDateTime.now());

                    Alert savedAlert = alertRepository.save(alert);

                    sendRecoveryNotification(monitor, savedAlert);
                });
    }

    private void handleSslAlertState(Monitor monitor, MonitorResult result) {
        if (result.getSslExpireDate() == null) {
            if (monitor.getUrl() == null || !monitor.getUrl().toLowerCase().startsWith("https")) {
                resolveSslAlertIfExists(monitor, AlertType.SSL_EXPIRING);
                resolveSslAlertIfExists(monitor, AlertType.SSL_EXPIRED);
            }
            return;
        }

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime sslWarningLimit = now.plusDays(30);

        if (result.getSslExpireDate().isBefore(now)) {
            resolveSslAlertIfExists(monitor, AlertType.SSL_EXPIRING);
            openSslAlertIfNeeded(
                    monitor,
                    AlertType.SSL_EXPIRED,
                    AlertSeverity.CRITICAL,
                    monitor.getName() + " SSL EXPIRED",
                    "SSL sertifikası sona ermiş görünüyor. Bitiş tarihi: " + result.getSslExpireDate()
            );
            return;
        }

        if (result.getSslExpireDate().isBefore(sslWarningLimit) || result.getSslExpireDate().isEqual(sslWarningLimit)) {
            resolveSslAlertIfExists(monitor, AlertType.SSL_EXPIRED);
            openSslAlertIfNeeded(
                    monitor,
                    AlertType.SSL_EXPIRING,
                    AlertSeverity.MEDIUM,
                    monitor.getName() + " SSL EXPIRING",
                    "SSL sertifikası 30 gün içinde sona erecek. Bitiş tarihi: " + result.getSslExpireDate()
            );
            return;
        }

        resolveSslAlertIfExists(monitor, AlertType.SSL_EXPIRING);
        resolveSslAlertIfExists(monitor, AlertType.SSL_EXPIRED);
    }

    private void openSslAlertIfNeeded(
            Monitor monitor,
            AlertType alertType,
            AlertSeverity severity,
            String title,
            String message
    ) {
        var existingOpenAlert = alertRepository
                .findFirstByMonitorIdAndAlertTypeAndStatusOrderByOpenedAtDesc(
                        monitor.getId(),
                        alertType,
                        AlertStatus.OPEN
                );

        if (existingOpenAlert.isPresent()) {
            return;
        }

        Alert alert = Alert.builder()
                .monitor(monitor)
                .alertType(alertType)
                .severity(severity)
                .status(AlertStatus.OPEN)
                .title(title)
                .message(message)
                .openedAt(LocalDateTime.now())
                .acknowledged(false)
                .build();

        Alert savedAlert;

        try {
            savedAlert = alertRepository.saveAndFlush(alert);
        } catch (DataIntegrityViolationException exception) {
            return;
        }

        if (!shouldSendEmailNotification(monitor, savedAlert)) {
            return;
        }

        String recipient = resolveNotificationRecipient(monitor);

        notificationService.sendAlertOpenedNotification(savedAlert, recipient);
    }

    private void resolveSslAlertIfExists(Monitor monitor, AlertType alertType) {
        alertRepository
                .findFirstByMonitorIdAndAlertTypeAndStatusOrderByOpenedAtDesc(
                        monitor.getId(),
                        alertType,
                        AlertStatus.OPEN
                )
                .ifPresent(alert -> {
                    alert.setStatus(AlertStatus.RESOLVED);
                    alert.setClosedAt(LocalDateTime.now());
                    alertRepository.save(alert);
                });
    }

    private void sendRecoveryNotification(Monitor monitor, Alert alert) {
        if (!shouldSendEmailNotification(monitor, alert)) {
            return;
        }

        String recipient = resolveNotificationRecipient(monitor);

        notificationService.sendAlertResolvedNotification(alert, recipient);
    }

    private void sendOpenAlertReminderIfDue(Monitor monitor, Alert alert) {
        if (!shouldSendEmailNotification(monitor, alert)) {
            return;
        }

        String recipient = resolveNotificationRecipient(monitor);

        notificationService.sendOpenAlertReminderIfDue(alert, recipient);
    }

    private boolean shouldSendEmailNotification(Monitor monitor, Alert alert) {
        UserSettings settings = userSettingsRepository.findByUserId(monitor.getUser().getId())
                .orElse(null);

        if (settings == null) {
            return true;
        }

        if (!Boolean.TRUE.equals(settings.getEmailNotificationsEnabled())) {
            return false;
        }

        return isAlertSeverityAllowed(alert.getSeverity(), settings.getAlertThreshold());
    }

    private String resolveNotificationRecipient(Monitor monitor) {
        UserSettings settings = userSettingsRepository.findByUserId(monitor.getUser().getId())
                .orElse(null);

        if (settings == null) {
            return monitor.getUser().getEmail();
        }

        String notificationEmail = settings.getNotificationEmail();

        if (notificationEmail == null || notificationEmail.isBlank()) {
            return monitor.getUser().getEmail();
        }

        return notificationEmail;
    }

    private boolean isAlertSeverityAllowed(AlertSeverity alertSeverity, AlertSeverity threshold) {
        if (threshold == null) {
            return true;
        }

        return severityRank(alertSeverity) >= severityRank(threshold);
    }

    private int severityRank(AlertSeverity severity) {
        if (severity == null) {
            return 0;
        }

        return switch (severity) {
            case LOW -> 1;
            case MEDIUM -> 2;
            case HIGH -> 3;
            case CRITICAL -> 4;
        };
    }

    private String buildDownAlertMessage(MonitorResult result) {
        if (result.getErrorMessage() != null && !result.getErrorMessage().isBlank()) {
            return "Monitor DOWN oldu. Hata: " + result.getErrorMessage();
        }

        if (result.getStatusCode() != null) {
            return "Monitor beklenen status code değerini dönmedi. Gelen status code: "
                    + result.getStatusCode();
        }

        return "Monitor DOWN oldu.";
    }

    private AlertResponse mapToResponse(Alert alert) {
        return AlertResponse.builder()
                .id(alert.getId())
                .monitorId(alert.getMonitor().getId())
                .monitorName(alert.getMonitor().getName())
                .alertType(alert.getAlertType())
                .severity(alert.getSeverity())
                .status(alert.getStatus())
                .title(alert.getTitle())
                .message(alert.getMessage())
                .openedAt(alert.getOpenedAt())
                .closedAt(alert.getClosedAt())
                .acknowledged(alert.getAcknowledged())
                .acknowledgedAt(alert.getAcknowledgedAt())
                .build();
    }
}
