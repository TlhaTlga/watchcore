package com.watchcore.monitorcheck.model;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ServerReachabilityData {

    private String resolvedIp;

    private Integer port;

    private Long connectionTime;
}
