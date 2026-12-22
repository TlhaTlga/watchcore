package com.watchcore.monitorcheck.model;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class ServerMetricsData {

    private BigDecimal cpuUsage;

    private BigDecimal memoryUsage;

    private BigDecimal diskUsage;

    private Long networkIn;

    private Long networkOut;

    private Long uptime;

    private BigDecimal loadAverage;

    private Integer processCount;
}
