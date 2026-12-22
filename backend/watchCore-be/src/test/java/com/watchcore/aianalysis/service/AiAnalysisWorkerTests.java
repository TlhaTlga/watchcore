package com.watchcore.aianalysis.service;

import com.watchcore.aianalysis.entity.AiAnalysis;
import com.watchcore.aianalysis.enums.AiAnalysisStatus;
import com.watchcore.aianalysis.model.AiExplanation;
import com.watchcore.aianalysis.provider.AiExplanationProvider;
import com.watchcore.aianalysis.repository.AiAnalysisRepository;
import com.watchcore.fingerprint.entity.MonitorFingerprint;
import com.watchcore.monitor.entity.Monitor;
import com.watchcore.monitor.enums.MonitorStatus;
import com.watchcore.monitor.enums.MonitorType;
import com.watchcore.monitorresult.entity.MonitorResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AiAnalysisWorkerTests {

    @Mock
    private AiAnalysisRepository analysisRepository;

    @Mock
    private AiExplanationProvider explanationProvider;

    private AiAnalysisWorker worker;

    @BeforeEach
    void setUp() {
        worker = new AiAnalysisWorker(
                analysisRepository,
                explanationProvider
        );
    }

    @Test
    void storesProviderExplanation() {
        UUID analysisId = UUID.randomUUID();
        AiAnalysis analysis = createAnalysis(analysisId);

        when(analysisRepository.findWithContextById(analysisId))
                .thenReturn(Optional.of(analysis));
        when(explanationProvider.explain(any()))
                .thenReturn(Optional.of(new AiExplanation(
                        "Yanıt süresi olağan aralığın üzerinde.",
                        "Geçici yük artışı olası nedenlerden biridir.",
                        "Sunucu yükünü ve bağımlılık gecikmelerini inceleyin.",
                        new BigDecimal("0.82"),
                        "gpt-5-nano-2025-08-07"
                )));

        worker.analyze(analysisId);

        ArgumentCaptor<AiAnalysis> captor =
                ArgumentCaptor.forClass(AiAnalysis.class);
        verify(analysisRepository).save(captor.capture());
        AiAnalysis saved = captor.getValue();

        assertEquals(AiAnalysisStatus.READY, saved.getStatus());
        assertEquals(
                "Yanıt süresi olağan aralığın üzerinde.",
                saved.getProblem()
        );
        assertEquals(new BigDecimal("0.82"), saved.getConfidenceScore());
        assertNull(saved.getErrorMessage());
    }

    @Test
    void marksAnalysisFailedWithoutBreakingCheckFlow() {
        UUID analysisId = UUID.randomUUID();
        AiAnalysis analysis = createAnalysis(analysisId);

        when(analysisRepository.findWithContextById(analysisId))
                .thenReturn(Optional.of(analysis));
        when(explanationProvider.explain(any()))
                .thenThrow(new IllegalStateException("API timeout"));

        worker.analyze(analysisId);

        ArgumentCaptor<AiAnalysis> captor =
                ArgumentCaptor.forClass(AiAnalysis.class);
        verify(analysisRepository).save(captor.capture());

        assertEquals(
                AiAnalysisStatus.FAILED,
                captor.getValue().getStatus()
        );
        assertEquals("API timeout", captor.getValue().getErrorMessage());
    }

    private AiAnalysis createAnalysis(UUID analysisId) {
        Monitor monitor = Monitor.builder()
                .monitorType(MonitorType.HTTP)
                .build();
        MonitorResult result = MonitorResult.builder()
                .monitor(monitor)
                .status(MonitorStatus.DEGRADED)
                .statusCode(200)
                .errorType("RESPONSE_TIME_ANOMALY")
                .build();
        MonitorFingerprint fingerprint = MonitorFingerprint.builder()
                .monitorResult(result)
                .baselineReady(true)
                .baselineSampleSize(30)
                .anomalyScore(4.8)
                .anomalous(true)
                .features(Map.of("responseTimeMs", 840.0))
                .baselineMedians(Map.of("responseTimeMs", 120.0))
                .deviationScores(Map.of("responseTimeMs", 4.8))
                .reasons(List.of("responseTimeMs"))
                .build();
        result.setFingerprint(fingerprint);

        return AiAnalysis.builder()
                .id(analysisId)
                .monitorResult(result)
                .status(AiAnalysisStatus.PROCESSING)
                .build();
    }
}
