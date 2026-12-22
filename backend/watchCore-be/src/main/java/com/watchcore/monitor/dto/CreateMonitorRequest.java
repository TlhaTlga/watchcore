package com.watchcore.monitor.dto;

import com.watchcore.monitor.enums.MonitorType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateMonitorRequest {

    @NotBlank(message = "Monitor adı boş olamaz.")
    @Size(max = 150, message = "Monitor adı en fazla 150 karakter olabilir.")
    private String name;

    @Size(max = 1000, message = "Açıklama en fazla 1000 karakter olabilir.")
    private String description;

    @NotNull(message = "Monitor tipi boş olamaz.")
    private MonitorType monitorType;

    @Size(max = 500, message = "URL en fazla 500 karakter olabilir.")
    private String url;

    @Size(max = 255, message = "Host en fazla 255 karakter olabilir.")
    private String host;

    @Min(value = 1, message = "Port en az 1 olmalıdır.")
    @Max(value = 65535, message = "Port en fazla 65535 olabilir.")
    private Integer port;

    @Size(max = 10, message = "Request method en fazla 10 karakter olabilir.")
    private String requestMethod;

    @Min(value = 100, message = "Expected status code en az 100 olmalıdır.")
    @Max(value = 599, message = "Expected status code en fazla 599 olabilir.")
    private Integer expectedStatusCode;

    @NotNull(message = "Timeout boş olamaz.")
    @Min(value = 1000, message = "Timeout en az 1000 ms olmalıdır.")
    @Max(value = 60000, message = "Timeout en fazla 60000 ms olabilir.")
    private Integer timeout;

    @NotNull(message = "Check interval boş olamaz.")
    @Min(value = 30, message = "Check interval en az 30 saniye olmalıdır.")
    private Integer checkInterval;
}