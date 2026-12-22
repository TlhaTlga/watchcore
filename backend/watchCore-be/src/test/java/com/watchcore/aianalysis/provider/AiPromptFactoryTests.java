package com.watchcore.aianalysis.provider;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.watchcore.aianalysis.config.AiAnalysisProperties;
import com.watchcore.aianalysis.model.AiExplanationContext;
import com.watchcore.monitor.enums.MonitorStatus;
import com.watchcore.monitor.enums.MonitorType;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AiPromptFactoryTests {

    @Test
    void serializesOnlyStructuredTelemetry() {
        AiAnalysisProperties properties = new AiAnalysisProperties();
        properties.setLanguage("tr");
        AiPromptFactory factory = new AiPromptFactory(
                new ObjectMapper(),
                properties
        );
        AiExplanationContext context = new AiExplanationContext(
                MonitorType.HTTP,
                MonitorStatus.DEGRADED,
                200,
                "RESPONSE_TIME_ANOMALY",
                true,
                30,
                4.8,
                Map.of("responseTimeMs", 840.0),
                Map.of("responseTimeMs", 120.0),
                Map.of("responseTimeMs", 4.8),
                List.of("responseTimeMs")
        );

        String input = factory.input(context);

        assertTrue(input.contains("\"monitorType\":\"HTTP\""));
        assertTrue(input.contains("\"anomalyScore\":4.8"));
        assertFalse(input.contains("url"));
        assertFalse(input.contains("description"));
        assertFalse(input.contains("apiKey"));
        assertTrue(factory.instructions().contains("Turkish"));
    }
}
