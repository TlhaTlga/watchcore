package com.watchcore.aianalysis.service;

import com.watchcore.aianalysis.entity.AiAnalysis;
import com.watchcore.aianalysis.enums.AiAnalysisStatus;
import com.watchcore.aianalysis.provider.AiExplanationProvider;
import com.watchcore.aianalysis.repository.AiAnalysisRepository;
import com.watchcore.fingerprint.entity.MonitorFingerprint;
import com.watchcore.monitor.enums.MonitorStatus;
import com.watchcore.monitorresult.entity.MonitorResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.doThrow;

@ExtendWith(MockitoExtension.class)
class AiAnalysisServiceTests {

    @Mock
    private AiAnalysisRepository analysisRepository;

    @Mock
    private AiExplanationProvider explanationProvider;

    @Mock
    private AiAnalysisWorker analysisWorker;

    private AiAnalysisService analysisService;

    @BeforeEach
    void setUp() {
        analysisService = new AiAnalysisService(
                analysisRepository,
                explanationProvider,
                analysisWorker
        );
    }

    @Test
    void skipsNormalFingerprint() {
        MonitorResult result = MonitorResult.builder()
                .status(MonitorStatus.UP)
                .build();
        MonitorFingerprint fingerprint = MonitorFingerprint.builder()
                .anomalous(false)
                .anomalyScore(0.2)
                .build();

        AiAnalysis analysis = analysisService.requestAnalysis(
                result,
                fingerprint
        );

        assertNull(analysis);
        verify(analysisRepository, never()).save(any());
        verify(analysisWorker, never()).analyze(any());
    }

    @Test
    void createsProcessingAnalysisForAnomaly() {
        UUID analysisId = UUID.randomUUID();
        MonitorResult result = MonitorResult.builder()
                .status(MonitorStatus.DOWN)
                .build();
        MonitorFingerprint fingerprint = MonitorFingerprint.builder()
                .anomalous(true)
                .anomalyScore(10.0)
                .build();

        when(explanationProvider.isAvailable()).thenReturn(true);
        when(analysisRepository.save(any(AiAnalysis.class)))
                .thenAnswer(invocation -> {
                    AiAnalysis analysis = invocation.getArgument(0);
                    analysis.setId(analysisId);
                    return analysis;
                });

        AiAnalysis analysis = analysisService.requestAnalysis(
                result,
                fingerprint
        );

        assertEquals(AiAnalysisStatus.PROCESSING, analysis.getStatus());
        assertEquals("CRITICAL", analysis.getPriority().name());
        assertSame(analysis, result.getAiAnalysis());
        verify(analysisWorker).analyze(analysisId);
    }

    @Test
    void skipsAnomalyWhenProviderIsDisabled() {
        MonitorResult result = MonitorResult.builder()
                .status(MonitorStatus.DEGRADED)
                .build();
        MonitorFingerprint fingerprint = MonitorFingerprint.builder()
                .anomalous(true)
                .anomalyScore(5.0)
                .build();

        when(explanationProvider.isAvailable()).thenReturn(false);

        AiAnalysis analysis = analysisService.requestAnalysis(
                result,
                fingerprint
        );

        assertNull(analysis);
        verify(analysisRepository, never()).save(any());
        verify(analysisWorker, never()).analyze(any());
    }

    @Test
    void marksAnalysisFailedWhenAsyncQueueRejectsTask() {
        UUID analysisId = UUID.randomUUID();
        MonitorResult result = MonitorResult.builder()
                .status(MonitorStatus.DEGRADED)
                .build();
        MonitorFingerprint fingerprint = MonitorFingerprint.builder()
                .anomalous(true)
                .anomalyScore(5.0)
                .build();

        when(explanationProvider.isAvailable()).thenReturn(true);
        when(analysisRepository.save(any(AiAnalysis.class)))
                .thenAnswer(invocation -> {
                    AiAnalysis analysis = invocation.getArgument(0);
                    analysis.setId(analysisId);
                    return analysis;
                });
        doThrow(new IllegalStateException("queue full"))
                .when(analysisWorker)
                .analyze(analysisId);

        AiAnalysis analysis = analysisService.requestAnalysis(
                result,
                fingerprint
        );

        assertEquals(AiAnalysisStatus.FAILED, analysis.getStatus());
        assertEquals(
                "AI açıklama işi kuyruğa alınamadı.",
                analysis.getErrorMessage()
        );
        verify(analysisRepository,
                org.mockito.Mockito.times(2)).save(any());
    }
}
