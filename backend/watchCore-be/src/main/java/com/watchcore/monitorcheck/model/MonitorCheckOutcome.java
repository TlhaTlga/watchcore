package com.watchcore.monitorcheck.model;

import com.watchcore.monitor.enums.MonitorStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder(toBuilder = true)
public class MonitorCheckOutcome {

    private MonitorStatus status;

    private Integer statusCode;

    private Long responseTime;

    private Long responseSize;

    private Boolean sslValid;

    private LocalDateTime sslExpireDate;

    private Long dnsLookupTime;

    private String errorType;

    private String errorMessage;

    private PingMetricsData pingMetrics;

    private ServerReachabilityData serverReachability;

    private ServerMetricsData serverMetrics;

    private SslInspectionData sslInspection;
}
