package com.watchcore.notification.controller;

import com.watchcore.notification.dto.NotificationLogResponse;
import com.watchcore.notification.service.NotificationLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationLogService notificationLogService;

    //frontende dönen log DTO'su
    @GetMapping("/logs")
    public ResponseEntity<List<NotificationLogResponse>> getCurrentUserNotificationLogs(
            Authentication authentication
    ) {
        String userEmail = authentication.getName();

        List<NotificationLogResponse> response =
                notificationLogService.getCurrentUserNotificationLogs(userEmail);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/logs/alerts/{alertId}")
    public ResponseEntity<List<NotificationLogResponse>> getAlertNotificationLogs(
            Authentication authentication,
            @PathVariable UUID alertId
    ) {
        String userEmail = authentication.getName();

        List<NotificationLogResponse> response =
                notificationLogService.getAlertNotificationLogs(userEmail, alertId);

        return ResponseEntity.ok(response);
    }
}