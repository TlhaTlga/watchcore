package com.watchcore.aianalysis.provider;

//json objesi oluşturmak ve okumak için kullanılırlar.
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import com.watchcore.aianalysis.config.AiAnalysisProperties;
import com.watchcore.aianalysis.model.AiExplanation;
import com.watchcore.aianalysis.model.AiExplanationContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Optional;


@Component
public class OpenAiExplanationProvider
        implements AiExplanationProvider {

    private final AiAnalysisProperties properties;

    private final AiPromptFactory promptFactory;

    private final ObjectMapper objectMapper;

    private final HttpClient httpClient;

    @Autowired //sınıfta public constructor ve package-private constructor olmak üzere iki adet constructor var. Bunları yönetmek için bu anotasyon kullanılır.
    //spring uygulamayı başlatırken bu constructoru kullanır.
    // aianalysisproperties içindeki timout değeri kadar zaman aşımı olacak bir httpclient oluşturur.
    public OpenAiExplanationProvider(
            AiAnalysisProperties properties,
            AiPromptFactory promptFactory,
            ObjectMapper objectMapper
    ) {
        //diğer constructorun çağrılmaıs için kullanılır.
        this(
                properties,
                promptFactory,
                objectMapper,
                //open apiye bağlanırken timeout süresi ayarlanıyor.
                HttpClient.newBuilder()
                        .connectTimeout(Duration.ofSeconds(
                                properties.getTimeoutSeconds()
                        ))
                        .build()
        );
    }

    //ikinci constructor (package-private)
    //test kolaylığı için kullanılır
    //testlerde özel/fake httpCliennt verebilmek için ikinci constructor
    OpenAiExplanationProvider(
            AiAnalysisProperties properties,
            AiPromptFactory promptFactory,
            ObjectMapper objectMapper,
            HttpClient httpClient
    ) {
        this.properties = properties;
        this.promptFactory = promptFactory;
        this.objectMapper = objectMapper;
        this.httpClient = httpClient;
    }

    @Override//isteği atmadan önce güvenlik kontrolü yapar
    //Aı özelliği açık mı, API key var mı, model seçili mi? Kontrol eder.
    //Bu şartların hepsi eksiksiz sağlanmazsa provider api çağrısı yapmıyor.
    public boolean isAvailable() {
        return properties.isEnabled()
                && properties.getApiKey() != null
                && !properties.getApiKey().isBlank()
                && properties.getModel() != null
                && !properties.getModel().isBlank();
    }

    @Override
    //parametre olarak ai'a gönderilecek olan telemetry/anomaly/context verilerini alır
    public Optional<AiExplanation> explain(
            AiExplanationContext context
    ) {
        if (!isAvailable()) {
            return Optional.empty();
        }

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(normalizedBaseUrl() + "/v1/responses"))
                    .timeout(Duration.ofSeconds(
                            properties.getTimeoutSeconds()
                    ))
                    .header("Authorization",
                            "Bearer " + properties.getApiKey())
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(
                            requestBody(context)
                    ))
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() < 200
                    || response.statusCode() >= 300) {
                throw new IllegalStateException(
                        "OpenAI API isteği başarısız oldu. HTTP "
                                + response.statusCode()
                );
            }

            return Optional.of(parseResponse(response.body()));
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(
                    "OpenAI API isteği kesintiye uğradı.",
                    exception
            );
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "OpenAI API yanıtı işlenemedi.",
                    exception
            );
        }
    }

    private String requestBody(
            AiExplanationContext context
    ) throws IOException {
        ObjectNode root = objectMapper.createObjectNode();
        root.put("model", properties.getModel());
        root.put("store", false);
        root.put("instructions", promptFactory.instructions());
        root.put("input", promptFactory.input(context));
        root.put("max_output_tokens", 600);

        ObjectNode schema = objectMapper.createObjectNode();
        schema.put("type", "object");
        schema.put("additionalProperties", false);

        ObjectNode fields = schema.putObject("properties");
        addStringField(fields, "problem");
        addStringField(fields, "possibleReason");
        addStringField(fields, "recommendation");

        ObjectNode confidence = fields.putObject("confidenceScore");
        confidence.put("type", "number");
        confidence.put("minimum", 0);
        confidence.put("maximum", 1);

        ArrayNode required = schema.putArray("required");
        required.add("problem");
        required.add("possibleReason");
        required.add("recommendation");
        required.add("confidenceScore");

        ObjectNode format = root.putObject("text")
                .putObject("format");
        format.put("type", "json_schema");
        format.put("name", "watchcore_anomaly_explanation");
        format.put("strict", true);
        format.set("schema", schema);

        return objectMapper.writeValueAsString(root);
    }

    private void addStringField(
            ObjectNode fields,
            String name
    ) {
        fields.putObject(name).put("type", "string");
    }

    private AiExplanation parseResponse(String responseBody)
            throws IOException {
        JsonNode root = objectMapper.readTree(responseBody);
        String outputText = findOutputText(root);

        if (outputText == null || outputText.isBlank()) {
            throw new IllegalStateException(
                    "OpenAI API metin çıktısı döndürmedi."
            );
        }

        JsonNode explanation = objectMapper.readTree(outputText);
        return new AiExplanation(
                requiredText(explanation, "problem"),
                requiredText(explanation, "possibleReason"),
                requiredText(explanation, "recommendation"),
                requiredDecimal(explanation, "confidenceScore"),
                root.path("model").asText(properties.getModel())
        );
    }

    private String findOutputText(JsonNode root) {
        for (JsonNode output : root.path("output")) {
            for (JsonNode content : output.path("content")) {
                if ("output_text".equals(content.path("type").asText())
                        && content.hasNonNull("text")) {
                    return content.path("text").asText();
                }
            }
        }

        return null;
    }

    private String requiredText(
            JsonNode node,
            String fieldName
    ) {
        String value = node.path(fieldName).asText();

        if (value.isBlank()) {
            throw new IllegalStateException(
                    "OpenAI API eksik alan döndürdü: " + fieldName
            );
        }

        return value;
    }

    private BigDecimal requiredDecimal(
            JsonNode node,
            String fieldName
    ) {
        if (!node.path(fieldName).isNumber()) {
            throw new IllegalStateException(
                    "OpenAI API eksik alan döndürdü: " + fieldName
            );
        }

        BigDecimal value = node.path(fieldName).decimalValue();

        if (value.compareTo(BigDecimal.ZERO) < 0
                || value.compareTo(BigDecimal.ONE) > 0) {
            throw new IllegalStateException(
                    "OpenAI API geçersiz güven puanı döndürdü."
            );
        }

        return value;
    }

    private String normalizedBaseUrl() {
        String baseUrl = properties.getBaseUrl();
        return baseUrl.endsWith("/")
                ? baseUrl.substring(0, baseUrl.length() - 1)
                : baseUrl;
    }
}
