package com.watchcore.aianalysis.provider;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.watchcore.aianalysis.config.AiAnalysisProperties;
import com.watchcore.aianalysis.model.AiExplanation;
import com.watchcore.aianalysis.model.AiExplanationContext;
import com.watchcore.monitor.enums.MonitorStatus;
import com.watchcore.monitor.enums.MonitorType;
import org.junit.jupiter.api.Test;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SuppressWarnings({"unchecked", "rawtypes"})
class OpenAiExplanationProviderTests {

    @Test
    void parsesStructuredResponsesOutput() throws Exception {
        AiAnalysisProperties properties = enabledProperties();
        ObjectMapper objectMapper = new ObjectMapper();
        AiPromptFactory promptFactory = new AiPromptFactory(
                objectMapper,
                properties
        );
        HttpClient httpClient = mock(HttpClient.class);
        @SuppressWarnings("unchecked")
        HttpResponse<String> response = mock(HttpResponse.class);
        OpenAiExplanationProvider provider =
                new OpenAiExplanationProvider(
                        properties,
                        promptFactory,
                        objectMapper,
                        httpClient
                );

        when(response.statusCode()).thenReturn(200);
        when(response.body()).thenReturn("""
                {
                  "model": "gpt-5-nano-2025-08-07",
                  "output": [{
                    "type": "message",
                    "content": [{
                      "type": "output_text",
                      "text": "{\\"problem\\":\\"Latency anomaly\\",\\"possibleReason\\":\\"Temporary load\\",\\"recommendation\\":\\"Inspect dependencies\\",\\"confidenceScore\\":0.76}"
                    }]
                  }]
                }
                """);
        when(httpClient.send(
                any(HttpRequest.class),
                any(HttpResponse.BodyHandler.class)
        )).thenReturn(response);

        Optional<AiExplanation> explanation =
                provider.explain(context());

        assertTrue(explanation.isPresent());
        assertEquals("Latency anomaly", explanation.get().problem());
        assertEquals(
                "gpt-5-nano-2025-08-07",
                explanation.get().model()
        );
    }

    @Test
    void doesNotCallNetworkWhenDisabled() throws Exception {
        AiAnalysisProperties properties = enabledProperties();
        properties.setEnabled(false);
        ObjectMapper objectMapper = new ObjectMapper();
        HttpClient httpClient = mock(HttpClient.class);
        OpenAiExplanationProvider provider =
                new OpenAiExplanationProvider(
                        properties,
                        new AiPromptFactory(objectMapper, properties),
                        objectMapper,
                        httpClient
                );

        assertTrue(provider.explain(context()).isEmpty());
        verify(httpClient, never()).send(any(), any());
    }

    private AiAnalysisProperties enabledProperties() {
        AiAnalysisProperties properties = new AiAnalysisProperties();
        properties.setEnabled(true);
        properties.setApiKey("test-key");
        properties.setModel("gpt-5-nano");
        return properties;
    }

    private AiExplanationContext context() {
        return new AiExplanationContext(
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
    }
}
