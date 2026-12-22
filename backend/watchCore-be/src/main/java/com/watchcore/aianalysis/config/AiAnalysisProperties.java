package com.watchcore.aianalysis.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "watchcore.ai")
public class AiAnalysisProperties {

    private boolean enabled;

    private String apiKey = "";

    private String model = "gpt-5-nano";

    private String baseUrl = "https://api.openai.com";

    private int timeoutSeconds = 15;

    private String language = "tr";

}
