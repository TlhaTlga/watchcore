package com.watchcore.monitorresult.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class SslMetricsResponse {

    private Boolean valid;

    private Boolean trusted;

    private Boolean hostnameValid;

    private LocalDateTime validFrom;

    private LocalDateTime validUntil;

    private Long daysRemaining;

    private String issuer;

    private String subject;

    private String serialNumber;

    private String protocol;

    private String cipherSuite;

    private String errorType;

    private String errorMessage;
}
