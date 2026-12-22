package com.watchcore.aianalysis.service;

import com.watchcore.aianalysis.entity.AiAnalysis;
import com.watchcore.aianalysis.enums.AiAnalysisStatus;
import com.watchcore.aianalysis.model.AiExplanation;
import com.watchcore.aianalysis.model.AiExplanationContext;
import com.watchcore.aianalysis.provider.AiExplanationProvider;
import com.watchcore.aianalysis.repository.AiAnalysisRepository;
import com.watchcore.fingerprint.entity.MonitorFingerprint;
import com.watchcore.monitorresult.entity.MonitorResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AiAnalysisWorker {

    private final AiAnalysisRepository analysisRepository;

    private final AiExplanationProvider explanationProvider;

    @Async("aiAnalysisTaskExecutor")
    public void analyze(UUID analysisId) {
        AiAnalysis analysis = analysisRepository
                .findWithContextById(analysisId)
                .orElse(null);

        if (analysis == null) {
            return;
        }

        try {
            Optional<AiExplanation> explanation =
                    explanationProvider.explain(buildContext(analysis));

            if (explanation.isEmpty()) {
                fail(analysis, "AI sağlayıcısı kullanılabilir değil.");
                return;
            }

            AiExplanation value = explanation.get();
            analysis.setProblem(value.problem());
            analysis.setPossibleReason(value.possibleReason());
            analysis.setRecommendation(value.recommendation());
            analysis.setConfidenceScore(value.confidenceScore());
            analysis.setAiModel(value.model());
            analysis.setErrorMessage(null);
            analysis.setStatus(AiAnalysisStatus.READY);
            analysisRepository.save(analysis);
        } catch (RuntimeException exception) {
            fail(analysis, safeErrorMessage(exception));
            log.warn(
                    "AI anomaly explanation failed. analysisId={}, error={}",
                    analysisId,
                    exception.getMessage()
            );
        }
    }

    private AiExplanationContext buildContext(AiAnalysis analysis) {
        MonitorResult result = analysis.getMonitorResult();
        MonitorFingerprint fingerprint = result.getFingerprint();

        if (fingerprint == null) {
            throw new IllegalStateException(
                    "AI açıklaması için fingerprint bulunamadı."
            );
        }

        return new AiExplanationContext(
                result.getMonitor().getMonitorType(),
                result.getStatus(),
                result.getStatusCode(),
                result.getErrorType(),
                Boolean.TRUE.equals(fingerprint.getBaselineReady()),
                fingerprint.getBaselineSampleSize(),
                fingerprint.getAnomalyScore(),
                fingerprint.getFeatures(),
                fingerprint.getBaselineMedians(),
                fingerprint.getDeviationScores(),
                fingerprint.getReasons()
        );
    }

    private void fail(
            AiAnalysis analysis,
            String errorMessage
    ) {
        analysis.setStatus(AiAnalysisStatus.FAILED);
        analysis.setErrorMessage(errorMessage);
        analysisRepository.save(analysis);
    }

    private String safeErrorMessage(RuntimeException exception) {
        String message = exception.getMessage();

        if (message == null || message.isBlank()) {
            return "AI açıklaması oluşturulamadı.";
        }

        return message.length() > 500
                ? message.substring(0, 500)
                : message;
    }
}
