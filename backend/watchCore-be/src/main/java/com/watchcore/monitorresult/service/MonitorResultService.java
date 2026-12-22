package com.watchcore.monitorresult.service;

import com.watchcore.aianalysis.dto.AiAnalysisResponse;
import com.watchcore.aianalysis.entity.AiAnalysis;
import com.watchcore.common.exception.MonitorNotFoundException;
import com.watchcore.common.exception.UserNotFoundException;
import com.watchcore.fingerprint.entity.MonitorFingerprint;
import com.watchcore.monitor.entity.Monitor;
import com.watchcore.monitor.repository.MonitorRepository;
import com.watchcore.monitorresult.dto.MonitorResultResponse;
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
import com.watchcore.user.entity.User;
import com.watchcore.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MonitorResultService {

    private final UserRepository userRepository;

    private final MonitorRepository monitorRepository;

    private final MonitorResultRepository monitorResultRepository;

    public List<MonitorResultResponse> getMonitorResults(String userEmail, UUID monitorId) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(UserNotFoundException::new);

        Monitor monitor = monitorRepository.findByIdAndUserId(monitorId, user.getId())
                .orElseThrow(MonitorNotFoundException::new);

        return monitorResultRepository.findByMonitorIdOrderByCheckedAtDesc(monitor.getId())
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    public List<MonitorResultResponse> getLast10MonitorResults(String userEmail, UUID monitorId) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(UserNotFoundException::new);

        Monitor monitor = monitorRepository.findByIdAndUserId(monitorId, user.getId())
                .orElseThrow(MonitorNotFoundException::new);

        return monitorResultRepository.findTop10ByMonitorIdOrderByCheckedAtDesc(monitor.getId())
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    private MonitorResultResponse mapToResponse(MonitorResult result) {
        return MonitorResultResponse.builder()
                .id(result.getId())
                .status(result.getStatus())
                .statusCode(result.getStatusCode())
                .responseTime(result.getResponseTime())
                .responseSize(result.getResponseSize())
                .sslValid(result.getSslValid())
                .sslExpireDate(result.getSslExpireDate())
                .dnsLookupTime(result.getDnsLookupTime())
                .errorType(result.getErrorType())
                .errorMessage(result.getErrorMessage())
                .checkedAt(result.getCheckedAt())
                .pingMetrics(mapPingMetrics(result.getPingMetric()))
                .serverReachability(mapServerReachability(
                        result.getServerReachabilityMetric()
                ))
                .serverMetrics(mapServerMetrics(result.getServerMetric()))
                .sslMetrics(mapSslMetrics(result.getSslMetric()))
                .fingerprint(mapFingerprint(result.getFingerprint()))
                .aiAnalysis(mapAiAnalysis(result.getAiAnalysis()))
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
}
