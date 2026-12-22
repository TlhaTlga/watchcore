package com.watchcore.serveragent.service;

import com.watchcore.common.exception.AgentAuthenticationException;
import com.watchcore.common.exception.BadRequestException;
import com.watchcore.monitor.entity.Monitor;
import com.watchcore.monitor.enums.MonitorStatus;
import com.watchcore.monitor.enums.MonitorType;
import com.watchcore.monitorcheck.model.MonitorCheckOutcome;
import com.watchcore.monitorcheck.model.ServerMetricsData;
import com.watchcore.monitorcheck.service.MonitorCheckOrchestrator;
import com.watchcore.monitorresult.dto.MonitorCheckResponse;
import com.watchcore.serveragent.dto.AgentMetricsRequest;
import com.watchcore.serveragent.entity.ServerAgentCredential;
import com.watchcore.serveragent.repository.ServerAgentCredentialRepository;
import com.watchcore.serveragent.security.AgentTokenService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ServerAgentMetricsService {

    //cpui ram veya disk kullanımı 90.0 üzerindeyse kaynak kullanımı yüksek kabul ediliyor.
    private static final BigDecimal RESOURCE_WARNING_THRESHOLD =
            new BigDecimal("90.0");


    private final ServerAgentCredentialRepository credentialRepository;

    private final AgentTokenService agentTokenService;

    private final MonitorCheckOrchestrator monitorCheckOrchestrator;

    //agenttan gelen metrikleri sisteme almak için kullanılır.
    @Transactional
    public MonitorCheckResponse ingest(
            String agentToken,
            AgentMetricsRequest request
    ) {
        ServerAgentCredential credential = credentialRepository
                .findByTokenHash(agentTokenService.hash(agentToken))
                .orElseThrow(AgentAuthenticationException::new);
        Monitor monitor = credential.getMonitor();

        validateMonitor(monitor);//monitor tipi server mi monitor enabled mi kontrol eder

        List<String> exceededResources = exceededResources(request);
        MonitorStatus resourceStatus = exceededResources.isEmpty()
                ? MonitorStatus.UP
                : MonitorStatus.DEGRADED;
        MonitorStatus combinedStatus =
                monitor.getStatus() == MonitorStatus.DOWN
                        ? MonitorStatus.DOWN
                        : resourceStatus;
        MonitorCheckOutcome outcome = MonitorCheckOutcome.builder()
                .status(combinedStatus)
                .errorType(resolveErrorType(
                        combinedStatus,
                        exceededResources
                ))
                .errorMessage(resolveErrorMessage(
                        combinedStatus,
                        exceededResources
                ))
                .serverMetrics(mapMetrics(request))
                .build();

        credential.setLastSeenAt(LocalDateTime.now());
        credential.setLastStatus(resourceStatus);
        credentialRepository.save(credential);

        return monitorCheckOrchestrator.recordAgentCheck(
                monitor,
                outcome
        );
    }

    private List<String> exceededResources(
            AgentMetricsRequest request
    ) {
        List<String> exceededResources = new ArrayList<>();

        addIfExceeded(exceededResources, "CPU", request.getCpuUsage());
        addIfExceeded(exceededResources, "RAM", request.getMemoryUsage());
        addIfExceeded(exceededResources, "Disk", request.getDiskUsage());

        return exceededResources;
    }

    private void addIfExceeded(
            List<String> exceededResources,
            String resourceName,
            BigDecimal usage
    ) {
        if (usage.compareTo(RESOURCE_WARNING_THRESHOLD) >= 0) {
            exceededResources.add(resourceName);
        }
    }

    private String resolveErrorType(
            MonitorStatus combinedStatus,
            List<String> exceededResources
    ) {

        if (combinedStatus == MonitorStatus.DOWN) {
            return "TCP_RECHECK_REQUIRED";
        }

        return exceededResources.isEmpty()
                ? null
                : "RESOURCE_THRESHOLD_EXCEEDED";
    }

    private String resolveErrorMessage(
            MonitorStatus combinedStatus,
            List<String> exceededResources
    ) {
        if (combinedStatus == MonitorStatus.DOWN) {
            return "Agent çalışıyor ancak izlenen TCP portunun iyileştiği henüz doğrulanmadı.";
        }

        return exceededResources.isEmpty()
                ? null
                : "Yüksek kaynak kullanımı: "
                + String.join(", ", exceededResources);
    }

    private ServerMetricsData mapMetrics(
            AgentMetricsRequest request
    ) {
        return ServerMetricsData.builder()
                .cpuUsage(request.getCpuUsage())
                .memoryUsage(request.getMemoryUsage())
                .diskUsage(request.getDiskUsage())
                .networkIn(request.getNetworkIn())
                .networkOut(request.getNetworkOut())
                .uptime(request.getUptime())
                .loadAverage(request.getLoadAverage())
                .processCount(request.getProcessCount())
                .build();
    }

    private void validateMonitor(Monitor monitor) {
        if (monitor.getMonitorType() != MonitorType.SERVER) {
            throw new BadRequestException(
                    "Agent tokenı bir SERVER monitöre ait değil."
            );
        }

        if (!Boolean.TRUE.equals(monitor.getEnabled())) {
            throw new BadRequestException(
                    "Devre dışı SERVER monitörüne metrik gönderilemez."
            );
        }
    }
}
