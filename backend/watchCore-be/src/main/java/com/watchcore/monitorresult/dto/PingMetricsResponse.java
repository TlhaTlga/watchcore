package com.watchcore.monitorresult.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PingMetricsResponse {

    private String resolvedIp;

    private Integer packetsSent;

    private Integer packetsReceived;

    private Double packetLossPercent;

    private Double minRtt;

    private Double avgRtt;

    private Double maxRtt;

    private Double jitter;
}
