package com.watchcore.alert.controller;

import com.watchcore.alert.dto.AlertResponse;
import com.watchcore.alert.service.AlertService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/alerts")
@RequiredArgsConstructor
public class AlertController {

    private final AlertService alertService;


    //spring security kullanıcının gönderdiği Jwt doğrulamasını yaptıktan sonra giriş yapan
    //kullanıcının bilgilerini Authentication nesnesinin içine koyar
    @GetMapping
    public ResponseEntity<List<AlertResponse>> getCurrentUserAlerts(
            Authentication authentication
    ) {
        String userEmail = authentication.getName();//güvenlik açısından kullanıcının id ve mail bilgileri otomatik olarak tokendan alınır.

        List<AlertResponse> response = alertService.getCurrentUserAlerts(userEmail);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/monitors/{monitorId}")
    public ResponseEntity<List<AlertResponse>> getMonitorAlerts(
            Authentication authentication,
            @PathVariable UUID monitorId//url içindeki dinamil değişkenleri yakalar
    ) {
        String userEmail = authentication.getName();

        List<AlertResponse> response = alertService.getMonitorAlerts(userEmail, monitorId);

        return ResponseEntity.ok(response);
    }


    //uyarıyı okundu onalandı durumuna getirmek için kullanılır.
    @PatchMapping("/{alertId}/acknowledge")
    public ResponseEntity<AlertResponse> acknowledgeAlert(
            Authentication authentication,
            @PathVariable UUID alertId
    ) {
        String userEmail = authentication.getName();

        AlertResponse response = alertService.acknowledgeAlert(userEmail, alertId);

        return ResponseEntity.ok(response);
    }
}