package com.watchcore.monitorresult.dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class ServerMetricsResponse {

    private BigDecimal cpuUsage;

    private BigDecimal memoryUsage;

    private BigDecimal diskUsage;

    private Long networkIn;

    private Long networkOut;

    private Long uptime;

    private BigDecimal loadAverage;

    private Integer processCount;
}
