package com.watchcore.monitorresult.dto;

import com.watchcore.aianalysis.dto.AiAnalysisResponse;
import com.watchcore.monitor.enums.MonitorStatus;
import com.watchcore.screenshot.enums.ScreenshotStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Builder
public class MonitorCheckResponse {

    private UUID monitorId;

    private UUID resultId;

    private MonitorStatus status;

    private Integer statusCode;

    private Long responseTime;

    private Long responseSize;

    private String errorType;

    private String errorMessage;

    private LocalDateTime checkedAt;

    private ScreenshotStatus screenshotStatus;

    private PingMetricsResponse pingMetrics;

    private ServerReachabilityResponse serverReachability;

    private ServerMetricsResponse serverMetrics;

    private SslMetricsResponse sslMetrics;

    private FingerprintResponse fingerprint;

    private AiAnalysisResponse aiAnalysis;

    private UUID incidentId;
}
