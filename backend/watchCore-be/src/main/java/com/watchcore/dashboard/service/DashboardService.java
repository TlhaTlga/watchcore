package com.watchcore.dashboard.service;

import com.watchcore.alert.dto.AlertResponse;
import com.watchcore.alert.entity.Alert;
import com.watchcore.alert.enums.AlertStatus;
import com.watchcore.alert.repository.AlertRepository;
import com.watchcore.common.exception.UserNotFoundException;
import com.watchcore.dashboard.dto.DashboardSummaryResponse;
import com.watchcore.monitor.entity.Monitor;
import com.watchcore.monitor.enums.MonitorStatus;
import com.watchcore.monitor.repository.MonitorRepository;
import com.watchcore.monitorresult.repository.MonitorResultRepository;
import com.watchcore.user.entity.User;
import com.watchcore.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor// user, monitor, alert, monitorResult repositorylerini constructor injection ile sınıfa aktarır.
public class DashboardService {

    private final UserRepository userRepository;
    private final MonitorRepository monitorRepository;
    private final AlertRepository alertRepository;
    private final MonitorResultRepository monitorResultRepository;

    @Transactional(readOnly = true)//herhangi bir crud işlemi yapmaz yalnızca okur. 
    public DashboardSummaryResponse getCurrentUserSummary(String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(UserNotFoundException::new);

        List<Monitor> monitors = monitorRepository.findByUserId(user.getId());
        List<Alert> alerts = alertRepository.findByMonitorUserIdOrderByOpenedAtDesc(user.getId());

        long totalMonitors = monitors.size();

        long upMonitors = countMonitorsByStatus(monitors, MonitorStatus.UP);
        long downMonitors = countMonitorsByStatus(monitors, MonitorStatus.DOWN);
        long degradedMonitors = countMonitorsByStatus(monitors, MonitorStatus.DEGRADED);
        long unknownMonitors = countMonitorsByStatus(monitors, MonitorStatus.UNKNOWN);

        long openAlerts = countAlertsByStatus(alerts, AlertStatus.OPEN);
        long resolvedAlerts = countAlertsByStatus(alerts, AlertStatus.RESOLVED);

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime last24Hours = now.minusHours(24);
        LocalDateTime sslWarningLimit = now.plusDays(30);

        Long checksLast24Hours = monitorResultRepository.countChecksAfter(user.getId(), last24Hours);
        Long failuresLast24Hours = monitorResultRepository.countFailuresAfter(user.getId(), last24Hours);
        Double averageResponseTimeLast24Hours = monitorResultRepository.averageResponseTimeAfter(user.getId(), last24Hours);
        Long sslExpiringSoonCount = monitorResultRepository.countSslExpiringSoon(user.getId(), now, sslWarningLimit);
        LocalDateTime lastCheckedAt = monitorResultRepository.findLastCheckedAtByUserId(user.getId())
                .orElse(null);
        Long downResultsLast24Hours = monitorResultRepository.countDownResultsAfter(user.getId(), last24Hours);
        Long degradedResultsLast24Hours = monitorResultRepository.countDegradedResultsAfter(user.getId(), last24Hours);

        List<AlertResponse> recentAlerts = alerts.stream()
                .sorted(Comparator.comparing(Alert::getOpenedAt).reversed())
                .limit(10)
                .map(this::mapAlertToResponse)
                .toList();

        return DashboardSummaryResponse.builder()
                .totalMonitors(totalMonitors)
                .upMonitors(upMonitors)
                .downMonitors(downMonitors)
                .degradedMonitors(degradedMonitors)
                .unknownMonitors(unknownMonitors)
                .openAlerts(openAlerts)
                .resolvedAlerts(resolvedAlerts)
                .checksLast24Hours(checksLast24Hours)
                .failuresLast24Hours(failuresLast24Hours)
                .downResultsLast24Hours(downResultsLast24Hours)
                .degradedResultsLast24Hours(degradedResultsLast24Hours)
                .averageResponseTimeLast24Hours(averageResponseTimeLast24Hours)
                .sslExpiringSoonCount(sslExpiringSoonCount)
                .lastCheckedAt(lastCheckedAt)
                .recentAlerts(recentAlerts)
                .build();
    }

    private long countMonitorsByStatus(List<Monitor> monitors, MonitorStatus status) {
        return monitors.stream()
                .filter(monitor -> monitor.getStatus() == status)
                .count();
    }

    private long countAlertsByStatus(List<Alert> alerts, AlertStatus status) {
        return alerts.stream()
                .filter(alert -> alert.getStatus() == status)
                .count();
    }

    private AlertResponse mapAlertToResponse(Alert alert) {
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