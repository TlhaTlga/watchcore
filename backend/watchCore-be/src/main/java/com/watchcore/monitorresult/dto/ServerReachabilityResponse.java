package com.watchcore.monitorresult.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ServerReachabilityResponse {

    private String resolvedIp;

    private Integer port;

    private Long connectionTime;
}
