package com.watchcore.dashboard.controller;

import com.watchcore.dashboard.dto.DashboardSummaryResponse;
import com.watchcore.dashboard.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController//Rest API sınıfıdır. metodun döneceği DashboardSummaryResponse DTO'sunun otomatik olarak json formatına çevrileceği belirtilir.
@RequestMapping("/api/v1/dashboard")//Dashboard modülüne ait tüm isteklerin kök adresini tanımlar.
@RequiredArgsConstructor// DashboardService ile constructor injection ile tüm sınıfa yayar.
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/summary") //dashboard/summary adresine atılan istekleri karşılar
    public ResponseEntity<DashboardSummaryResponse> getSummary(
            Authentication authentication
    ) {
        String userEmail = authentication.getName();

        DashboardSummaryResponse response = dashboardService.getCurrentUserSummary(userEmail);

        return ResponseEntity.ok(response);
    }
}