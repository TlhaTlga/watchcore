package com.watchcore.notification.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "watchcore.notification.delivery")
public class NotificationDeliveryProperties {

    private boolean enabled = true;
    private int batchSize = 20;
    private int maxAttempts = 5;
    private long initialRetryDelaySeconds = 30;
    private long maxRetryDelaySeconds = 1800;
    private long processingTimeoutSeconds = 300;
}
