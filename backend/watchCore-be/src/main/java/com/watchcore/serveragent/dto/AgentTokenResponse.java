package com.watchcore.serveragent.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.UUID;

@Getter
@Builder
public class AgentTokenResponse {

    private UUID monitorId;

    private String token;

    private String metricsPath;
}
