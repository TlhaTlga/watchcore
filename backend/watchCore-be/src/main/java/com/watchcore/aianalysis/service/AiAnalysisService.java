package com.watchcore.aianalysis.service;

import com.watchcore.aianalysis.entity.AiAnalysis;
import com.watchcore.aianalysis.enums.AiAnalysisStatus;
import com.watchcore.aianalysis.provider.AiExplanationProvider;
import com.watchcore.aianalysis.repository.AiAnalysisRepository;
import com.watchcore.fingerprint.entity.MonitorFingerprint;
import com.watchcore.monitorresult.entity.MonitorResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AiAnalysisService {

    private final AiAnalysisRepository analysisRepository;

    private final AiExplanationProvider explanationProvider;

    private final AiAnalysisWorker analysisWorker;

    public AiAnalysis requestAnalysis(
            MonitorResult result,
            MonitorFingerprint fingerprint
    ) {
        if (fingerprint == null
                || !Boolean.TRUE.equals(fingerprint.getAnomalous())
                || !explanationProvider.isAvailable()) {
            return null;
        }

        AiAnalysis analysis = AiAnalysis.builder()
                .monitorResult(result)
                .status(AiAnalysisStatus.PROCESSING)
                .priority(AiPriorityResolver.resolve(
                        result.getStatus(),
                        fingerprint.getAnomalyScore()
                ))
                .build();

        AiAnalysis savedAnalysis = analysisRepository.save(analysis);
        result.setAiAnalysis(savedAnalysis);

        try {
            analysisWorker.analyze(savedAnalysis.getId());
        } catch (RuntimeException exception) {
            savedAnalysis.setStatus(AiAnalysisStatus.FAILED);
            savedAnalysis.setErrorMessage(
                    "AI açıklama işi kuyruğa alınamadı."
            );
            analysisRepository.save(savedAnalysis);
        }

        return savedAnalysis;
    }
}
