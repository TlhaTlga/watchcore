package com.watchcore.monitorcheck.service;

import com.watchcore.aianalysis.dto.AiAnalysisResponse;
import com.watchcore.aianalysis.entity.AiAnalysis;
import com.watchcore.aianalysis.service.AiAnalysisService;
import com.watchcore.alert.service.AlertService;
import com.watchcore.common.exception.MonitorNotFoundException;
import com.watchcore.common.exception.UserNotFoundException;
import com.watchcore.fingerprint.entity.MonitorFingerprint;
import com.watchcore.fingerprint.service.MonitorFingerprintService;
import com.watchcore.incident.entity.MonitorIncident;
import com.watchcore.incident.service.IncidentService;
import com.watchcore.monitor.entity.Monitor;
import com.watchcore.monitor.enums.MonitorStatus;
import com.watchcore.monitor.enums.MonitorType;
import com.watchcore.monitor.repository.MonitorRepository;
import com.watchcore.monitorcheck.checker.MonitorChecker;
import com.watchcore.monitorcheck.checker.MonitorCheckerRegistry;
import com.watchcore.monitorcheck.model.MonitorCheckOutcome;
import com.watchcore.monitorresult.dto.MonitorCheckResponse;
import com.watchcore.monitorresult.dto.PingMetricsResponse;
import com.watchcore.monitorresult.dto.ServerReachabilityResponse;
import com.watchcore.monitorresult.dto.ServerMetricsResponse;
import com.watchcore.monitorresult.dto.SslMetricsResponse;
import com.watchcore.monitorresult.dto.FingerprintResponse;
import com.watchcore.monitorresult.entity.MonitorResult;
import com.watchcore.monitorresult.entity.PingMetric;
import com.watchcore.monitorresult.entity.ServerMetric;
import com.watchcore.monitorresult.entity.ServerReachabilityMetric;
import com.watchcore.monitorresult.entity.SslMetric;
import com.watchcore.monitorresult.repository.MonitorResultRepository;
import com.watchcore.screenshot.enums.ScreenshotStatus;
import com.watchcore.screenshot.service.MonitorScreenshotService;
import com.watchcore.serveragent.service.ServerAgentHealthService;
import com.watchcore.user.entity.User;
import com.watchcore.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j//log nesnesini üretir
public class MonitorCheckOrchestrator {

    private final UserRepository userRepository;

    private final MonitorRepository monitorRepository;

    private final MonitorResultRepository monitorResultRepository;

    private final MonitorCheckerRegistry monitorCheckerRegistry;

    private final AlertService alertService;

    private final MonitorScreenshotService monitorScreenshotService;

    private final ServerAgentHealthService serverAgentHealthService;

    private final MonitorFingerprintService monitorFingerprintService;

    private final AiAnalysisService aiAnalysisService;

    private final IncidentService incidentService;

    public MonitorCheckResponse checkMonitor(String userEmail, UUID monitorId) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(UserNotFoundException::new);

        Monitor monitor = monitorRepository.findByIdAndUserId(
                        monitorId,
                        user.getId()
                )
                .orElseThrow(MonitorNotFoundException::new);

        return executeCheck(monitor, true);
    }

    public MonitorCheckResponse checkMonitorInternal(Monitor monitor) {
        return executeCheck(monitor, false);
    }

    private MonitorCheckResponse executeCheck(
            Monitor monitor,
            boolean manualCheck
    ) {
        MonitorChecker checker = monitorCheckerRegistry.getChecker(
                monitor.getMonitorType()
        );
        MonitorCheckOutcome outcome = checker.check(monitor);

        outcome = serverAgentHealthService.mergeWithReachability(
                monitor,
                outcome
        );

        return recordOutcome(monitor, outcome, manualCheck);
    }

    public MonitorCheckResponse recordAgentCheck(
            Monitor monitor,
            MonitorCheckOutcome outcome
    ) {
        return recordOutcome(monitor, outcome, false);
    }

    private MonitorCheckResponse recordOutcome(
            Monitor monitor,
            MonitorCheckOutcome outcome,
            boolean manualCheck
    ) {
        MonitorStatus previousStatus = monitor.getStatus();
        MonitorResult savedResult = saveResult(monitor, outcome);
        MonitorFingerprint fingerprint = analyzeFingerprint(savedResult);
        MonitorIncident incident = correlateIncident(
                savedResult,
                fingerprint
        );
        requestAiAnalysis(savedResult, fingerprint);
        updateMonitorState(monitor, outcome.getStatus());
        alertService.handleMonitorCheckResult(
                monitor,
                savedResult,
                previousStatus
        );

        ScreenshotStatus screenshotStatus = requestScreenshotIfNeeded(
                monitor,
                savedResult,
                outcome,
                manualCheck
        );

        return mapToResponse(
                monitor,
                savedResult,
                screenshotStatus,
                incident
        );
    }

    private MonitorResult saveResult(
            Monitor monitor,
            MonitorCheckOutcome outcome
    ) {
        MonitorResult result = MonitorResult.builder()
                .monitor(monitor)
                .status(outcome.getStatus())
                .statusCode(outcome.getStatusCode())
                .responseTime(outcome.getResponseTime())
                .responseSize(outcome.getResponseSize())
                .sslValid(outcome.getSslValid())
                .sslExpireDate(outcome.getSslExpireDate())
                .dnsLookupTime(outcome.getDnsLookupTime())
                .errorType(outcome.getErrorType())
                .errorMessage(outcome.getErrorMessage())
                .build();

        if (outcome.getPingMetrics() != null) {
            PingMetric pingMetric = PingMetric.builder()
                    .monitorResult(result)
                    .resolvedIp(outcome.getPingMetrics().getResolvedIp())
                    .packetsSent(outcome.getPingMetrics().getPacketsSent())
                    .packetsReceived(outcome.getPingMetrics().getPacketsReceived())
                    .packetLossPercent(outcome.getPingMetrics().getPacketLossPercent())
                    .minRtt(outcome.getPingMetrics().getMinRtt())
                    .avgRtt(outcome.getPingMetrics().getAvgRtt())
                    .maxRtt(outcome.getPingMetrics().getMaxRtt())
                    .jitter(outcome.getPingMetrics().getJitter())
                    .build();
            result.setPingMetric(pingMetric);
        }

        if (outcome.getServerReachability() != null) {
            ServerReachabilityMetric serverMetric =
                    ServerReachabilityMetric.builder()
                            .monitorResult(result)
                            .resolvedIp(outcome.getServerReachability().getResolvedIp())
                            .port(outcome.getServerReachability().getPort())
                            .connectionTime(outcome.getServerReachability().getConnectionTime())
                            .build();
            result.setServerReachabilityMetric(serverMetric);
        }

        if (outcome.getServerMetrics() != null) {
            ServerMetric serverMetric = ServerMetric.builder()
                    .monitorResult(result)
                    .cpuUsage(outcome.getServerMetrics().getCpuUsage())
                    .memoryUsage(outcome.getServerMetrics().getMemoryUsage())
                    .diskUsage(outcome.getServerMetrics().getDiskUsage())
                    .networkIn(outcome.getServerMetrics().getNetworkIn())
                    .networkOut(outcome.getServerMetrics().getNetworkOut())
                    .uptime(outcome.getServerMetrics().getUptime())
                    .loadAverage(outcome.getServerMetrics().getLoadAverage())
                    .processCount(outcome.getServerMetrics().getProcessCount())
                    .build();
            result.setServerMetric(serverMetric);
        }

        if (outcome.getSslInspection() != null) {
            SslMetric sslMetric = SslMetric.builder()
                    .monitorResult(result)
                    .valid(outcome.getSslInspection().getValid())
                    .trusted(outcome.getSslInspection().getTrusted())
                    .hostnameValid(outcome.getSslInspection().getHostnameValid())
                    .validFrom(outcome.getSslInspection().getValidFrom())
                    .validUntil(outcome.getSslInspection().getValidUntil())
                    .daysRemaining(outcome.getSslInspection().getDaysRemaining())
                    .issuer(outcome.getSslInspection().getIssuer())
                    .subject(outcome.getSslInspection().getSubject())
                    .serialNumber(outcome.getSslInspection().getSerialNumber())
                    .protocol(outcome.getSslInspection().getProtocol())
                    .cipherSuite(outcome.getSslInspection().getCipherSuite())
                    .errorType(outcome.getSslInspection().getErrorType())
                    .errorMessage(outcome.getSslInspection().getErrorMessage())
                    .build();
            result.setSslMetric(sslMetric);
        }

        return monitorResultRepository.save(result);
    }

    private void updateMonitorState(
            Monitor monitor,
            MonitorStatus currentStatus
    ) {
        monitor.setStatus(currentStatus);
        monitor.setLastCheckedAt(LocalDateTime.now());
        monitorRepository.save(monitor);
    }

    private ScreenshotStatus requestScreenshotIfNeeded(
            Monitor monitor,
            MonitorResult savedResult,
            MonitorCheckOutcome outcome,
            boolean manualCheck
    ) {
        if (!manualCheck
                || monitor.getMonitorType() != MonitorType.HTTP
                || (outcome.getStatus() != MonitorStatus.UP
                && outcome.getStatus() != MonitorStatus.DEGRADED)) {
            return null;
        }

        return monitorScreenshotService.requestCapture(
                savedResult,
                monitor.getUrl()
        );
    }

    private MonitorCheckResponse mapToResponse(
            Monitor monitor,
            MonitorResult result,
            ScreenshotStatus screenshotStatus,
            MonitorIncident incident
    ) {
        return MonitorCheckResponse.builder()
                .monitorId(monitor.getId())
                .resultId(result.getId())
                .status(result.getStatus())
                .statusCode(result.getStatusCode())
                .responseTime(result.getResponseTime())
                .responseSize(result.getResponseSize())
                .errorType(result.getErrorType())
                .errorMessage(result.getErrorMessage())
                .checkedAt(result.getCheckedAt())
                .screenshotStatus(screenshotStatus)
                .pingMetrics(mapPingMetrics(result.getPingMetric()))
                .serverReachability(mapServerReachability(
                        result.getServerReachabilityMetric()
                ))
                .serverMetrics(mapServerMetrics(result.getServerMetric()))
                .sslMetrics(mapSslMetrics(result.getSslMetric()))
                .fingerprint(mapFingerprint(result.getFingerprint()))
                .aiAnalysis(mapAiAnalysis(result.getAiAnalysis()))
                .incidentId(incident == null ? null : incident.getId())
                .build();
    }

    private PingMetricsResponse mapPingMetrics(PingMetric pingMetric) {
        if (pingMetric == null) {
            return null;
        }

        return PingMetricsResponse.builder()
                .resolvedIp(pingMetric.getResolvedIp())
                .packetsSent(pingMetric.getPacketsSent())
                .packetsReceived(pingMetric.getPacketsReceived())
                .packetLossPercent(pingMetric.getPacketLossPercent())
                .minRtt(pingMetric.getMinRtt())
                .avgRtt(pingMetric.getAvgRtt())
                .maxRtt(pingMetric.getMaxRtt())
                .jitter(pingMetric.getJitter())
                .build();
    }

    private ServerReachabilityResponse mapServerReachability(
            ServerReachabilityMetric serverMetric
    ) {
        if (serverMetric == null) {
            return null;
        }

        return ServerReachabilityResponse.builder()
                .resolvedIp(serverMetric.getResolvedIp())
                .port(serverMetric.getPort())
                .connectionTime(serverMetric.getConnectionTime())
                .build();
    }

    private ServerMetricsResponse mapServerMetrics(
            ServerMetric serverMetric
    ) {
        if (serverMetric == null) {
            return null;
        }

        return ServerMetricsResponse.builder()
                .cpuUsage(serverMetric.getCpuUsage())
                .memoryUsage(serverMetric.getMemoryUsage())
                .diskUsage(serverMetric.getDiskUsage())
                .networkIn(serverMetric.getNetworkIn())
                .networkOut(serverMetric.getNetworkOut())
                .uptime(serverMetric.getUptime())
                .loadAverage(serverMetric.getLoadAverage())
                .processCount(serverMetric.getProcessCount())
                .build();
    }

    private SslMetricsResponse mapSslMetrics(SslMetric sslMetric) {
        if (sslMetric == null) {
            return null;
        }

        return SslMetricsResponse.builder()
                .valid(sslMetric.getValid())
                .trusted(sslMetric.getTrusted())
                .hostnameValid(sslMetric.getHostnameValid())
                .validFrom(sslMetric.getValidFrom())
                .validUntil(sslMetric.getValidUntil())
                .daysRemaining(sslMetric.getDaysRemaining())
                .issuer(sslMetric.getIssuer())
                .subject(sslMetric.getSubject())
                .serialNumber(sslMetric.getSerialNumber())
                .protocol(sslMetric.getProtocol())
                .cipherSuite(sslMetric.getCipherSuite())
                .errorType(sslMetric.getErrorType())
                .errorMessage(sslMetric.getErrorMessage())
                .build();
    }

    private FingerprintResponse mapFingerprint(
            MonitorFingerprint fingerprint
    ) {
        if (fingerprint == null) {
            return null;
        }

        return FingerprintResponse.builder()
                .fingerprintHash(fingerprint.getFingerprintHash())
                .baselineReady(fingerprint.getBaselineReady())
                .baselineSampleSize(
                        fingerprint.getBaselineSampleSize()
                )
                .anomalyScore(fingerprint.getAnomalyScore())
                .anomalous(fingerprint.getAnomalous())
                .features(fingerprint.getFeatures())
                .baselineMedians(fingerprint.getBaselineMedians())
                .deviationScores(fingerprint.getDeviationScores())
                .reasons(fingerprint.getReasons())
                .build();
    }

    private AiAnalysisResponse mapAiAnalysis(AiAnalysis analysis) {
        if (analysis == null) {
            return null;
        }

        return AiAnalysisResponse.builder()
                .status(analysis.getStatus())
                .problem(analysis.getProblem())
                .possibleReason(analysis.getPossibleReason())
                .recommendation(analysis.getRecommendation())
                .priority(analysis.getPriority())
                .confidenceScore(analysis.getConfidenceScore())
                .aiModel(analysis.getAiModel())
                .errorMessage(analysis.getErrorMessage())
                .createdAt(analysis.getCreatedAt())
                .updatedAt(analysis.getUpdatedAt())
                .build();
    }

    private MonitorFingerprint analyzeFingerprint(MonitorResult result) {
        try {
            return monitorFingerprintService.analyze(result);
        } catch (RuntimeException exception) {
            log.warn(
                    "Fingerprint analysis failed. resultId={}, error={}",
                    result.getId(),
                    exception.getMessage()
            );
            return null;
        }
    }

    private void requestAiAnalysis(
            MonitorResult result,
            MonitorFingerprint fingerprint
    ) {
        try {
            aiAnalysisService.requestAnalysis(result, fingerprint);
        } catch (RuntimeException exception) {
            log.warn(
                    "AI analysis request failed. resultId={}, error={}",
                    result.getId(),
                    exception.getMessage()
            );
        }
    }

    private MonitorIncident correlateIncident(
            MonitorResult result,
            MonitorFingerprint fingerprint
    ) {
        try {
            return incidentService.handleResult(result, fingerprint);
        } catch (RuntimeException exception) {
            log.warn(
                    "Incident correlation failed. resultId={}, error={}",
                    result.getId(),
                    exception.getMessage()
            );
            return null;
        }
    }
}
