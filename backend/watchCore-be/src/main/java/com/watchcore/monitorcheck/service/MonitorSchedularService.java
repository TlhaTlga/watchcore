package com.watchcore.monitorcheck.service;

import com.watchcore.monitor.entity.Monitor;
import com.watchcore.monitor.enums.MonitorType;
import com.watchcore.monitor.repository.MonitorRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "watchcore.monitor.scheduler",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class MonitorSchedularService {

    private final MonitorRepository monitorRepository;

    private final MonitorCheckOrchestrator monitorCheckOrchestrator;

    @Scheduled(fixedDelay = 60000)
    public void checkDueMonitors() {
        List<Monitor> monitors =
                monitorRepository.findByEnabledTrueAndMonitorTypeIn(
                        List.of(
                                MonitorType.HTTP,
                                MonitorType.PING,
                                MonitorType.SERVER
                        )
                );

        log.info(
                "Scheduler started. Active supported monitor count: {}",
                monitors.size()
        );

        for (Monitor monitor : monitors) {
            if (!isMonitorDueForCheck(monitor)) {
                continue;
            }

            try {
                log.info("Checking monitor automatically. monitorId={}, name={}", monitor.getId(), monitor.getName());

                monitorCheckOrchestrator.checkMonitorInternal(monitor);

                log.info("Monitor checked successfully. monitorId={}, name={}", monitor.getId(), monitor.getName());

            } catch (Exception exception) {
                log.error(
                        "Monitor check failed. monitorId={}, name={}, error={}",
                        monitor.getId(),
                        monitor.getName(),
                        exception.getMessage()
                );
            }
        }
    }

    private boolean isMonitorDueForCheck(Monitor monitor) {
        if (monitor.getLastCheckedAt() == null) {
            return true;
        }

        LocalDateTime nextCheckTime = monitor.getLastCheckedAt()
                .plusSeconds(monitor.getCheckInterval());

        return !nextCheckTime.isAfter(LocalDateTime.now());
    }
}
