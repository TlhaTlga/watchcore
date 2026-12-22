package com.watchcore.aianalysis.provider;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.watchcore.aianalysis.config.AiAnalysisProperties;
import com.watchcore.aianalysis.model.AiExplanationContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AiPromptFactory {

    private final ObjectMapper objectMapper;

    private final AiAnalysisProperties properties;

    public String instructions() {
        return
                // Yapılandırılmış telemetri verilerinden izleme anomalilerini açıkla.
                // Deterministik WatchCore motoru sağlık durumunu ve anomali skorunu zaten belirledi.
                // Bu kararı asla değiştirme, ezme veya sorgulama.
                // Kesin bir kök neden iddia etme.
                // Gözlemlenen kanıtları olası nedenlerden açıkça ayır.
                // Kısa, güvenli ve uygulanabilir tek bir öneri ver.
                // Gizli bilgi, kimlik bilgisi, kaynak kod veya kişisel veri isteme ya da bunları çıkarımsama.
                // Yanıtı %s dilinde ver.
                """
                You explain monitoring anomalies from structured telemetry.
                The deterministic WatchCore engine has already decided the
                health state and anomaly score. Never change, override, or
                second-guess that decision. Do not claim a definite root cause.
                Clearly distinguish observed evidence from possible causes.
                Give one concise, safe, actionable recommendation. Do not ask
                for or infer secrets, credentials, source code, or personal data.
                Respond in %s.
                """.formatted(languageName(properties.getLanguage()));
    }

    //ai'a gönderilecek structured context objesini JSON string'e çevirir.
    public String input(AiExplanationContext context) {
        try {
            return objectMapper.writeValueAsString(context);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException(
                    "AI açıklama verisi serileştirilemedi.",
                    exception
            );
        }
    }

    private String languageName(String languageCode) {
        if (languageCode == null) {
            return "Turkish";
        }

        return switch (languageCode.trim().toLowerCase()) {
            case "en" -> "English";
            case "fr" -> "French";
            case "de" -> "German";
            default -> "Turkish";
        };
    }
}
