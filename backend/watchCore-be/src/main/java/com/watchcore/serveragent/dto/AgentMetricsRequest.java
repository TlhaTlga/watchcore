package com.watchcore.serveragent.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class AgentMetricsRequest {

    @NotNull(message = "CPU kullanımı zorunludur.")
    @DecimalMin(value = "0.0", message = "CPU kullanımı negatif olamaz.")
    @DecimalMax(value = "100.0", message = "CPU kullanımı 100 değerini aşamaz.")
    private BigDecimal cpuUsage;

    @NotNull(message = "Bellek kullanımı zorunludur.")
    @DecimalMin(value = "0.0", message = "Bellek kullanımı negatif olamaz.")
    @DecimalMax(value = "100.0", message = "Bellek kullanımı 100 değerini aşamaz.")
    private BigDecimal memoryUsage;

    @NotNull(message = "Disk kullanımı zorunludur.")
    @DecimalMin(value = "0.0", message = "Disk kullanımı negatif olamaz.")
    @DecimalMax(value = "100.0", message = "Disk kullanımı 100 değerini aşamaz.")
    private BigDecimal diskUsage;

    @Min(value = 0, message = "Gelen ağ verisi negatif olamaz.")
    private Long networkIn;

    @Min(value = 0, message = "Giden ağ verisi negatif olamaz.")
    private Long networkOut;

    @NotNull(message = "Uptime zorunludur.")
    @Min(value = 0, message = "Uptime negatif olamaz.")
    private Long uptime;

    @DecimalMin(value = "0.0", message = "Load average negatif olamaz.")
    private BigDecimal loadAverage;

    @Min(value = 0, message = "Process sayısı negatif olamaz.")
    private Integer processCount;
}
