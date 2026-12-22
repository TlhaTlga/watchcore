package com.watchcore.monitorresult.dto;

import com.watchcore.aianalysis.dto.AiAnalysisResponse;
import com.watchcore.monitor.enums.MonitorStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Builder
public class MonitorResultResponse {

    private UUID id;
    private MonitorStatus status;
    private Integer statusCode;
    private Long responseTime;
    private Long responseSize;
    private Boolean sslValid;
    private LocalDateTime sslExpireDate;
    private Long dnsLookupTime;
    private String errorType;
    private String errorMessage;
    private LocalDateTime checkedAt;
    private PingMetricsResponse pingMetrics;
    private ServerReachabilityResponse serverReachability;
    private ServerMetricsResponse serverMetrics;
    private SslMetricsResponse sslMetrics;
    private FingerprintResponse fingerprint;
    private AiAnalysisResponse aiAnalysis;
}
