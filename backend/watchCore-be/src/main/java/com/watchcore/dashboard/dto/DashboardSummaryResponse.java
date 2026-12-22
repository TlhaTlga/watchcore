package com.watchcore.dashboard.dto;

import com.watchcore.alert.dto.AlertResponse;
import lombok.Builder;
import lombok.Getter;

import java.util.List;
import java.time.LocalDateTime;

@Getter
@Builder//getter ve builderin birlikte kullanılması durumunda builder ile oluşturulan dto sonradan değiştirilemez .
public class DashboardSummaryResponse {

    private long totalMonitors;
    private long upMonitors;
    private long downMonitors;
    private long degradedMonitors;
    private long unknownMonitors;

    private long openAlerts;
    private long resolvedAlerts;

    private Long checksLast24Hours;
    private Long failuresLast24Hours;
    private Double averageResponseTimeLast24Hours;
    private Long sslExpiringSoonCount;
    private LocalDateTime lastCheckedAt;
    private Long downResultsLast24Hours;
    private Long degradedResultsLast24Hours;

    private List<AlertResponse> recentAlerts;//composition sayesinde istemcinin ek bir istek atmasına gerek kalmadan son uyarıları görmesi sağlanır.
}