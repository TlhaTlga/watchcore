package com.watchcore.fingerprint.service;

import com.watchcore.fingerprint.entity.MonitorFingerprint;
import com.watchcore.fingerprint.repository.MonitorFingerprintRepository;
import com.watchcore.monitor.entity.Monitor;
import com.watchcore.monitor.enums.MonitorStatus;
import com.watchcore.monitor.enums.MonitorType;
import com.watchcore.monitorresult.entity.MonitorResult;
import com.watchcore.monitorresult.repository.MonitorResultRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MonitorFingerprintServiceTests {

    @Mock
    private MonitorResultRepository monitorResultRepository;

    @Mock
    private MonitorFingerprintRepository fingerprintRepository;

    private MonitorFingerprintService fingerprintService;

    @BeforeEach
    void setUp() {
        fingerprintService = new MonitorFingerprintService(
                monitorResultRepository,
                fingerprintRepository,
                new MonitorFeatureExtractor(),
                new RobustBaselineAnalyzer()
        );
    }

    @Test
    void createsDeterministicFingerprintFromResultHistory() {
        UUID monitorId = UUID.randomUUID();
        UUID resultId = UUID.randomUUID();
        Monitor monitor = Monitor.builder()
                .id(monitorId)
                .monitorType(MonitorType.HTTP)
                .build();
        MonitorResult currentResult = MonitorResult.builder()
                .id(resultId)
                .monitor(monitor)
                .status(MonitorStatus.UP)
                .statusCode(200)
                .responseTime(104L)
                .responseSize(1024L)
                .build();
        when(monitorResultRepository
                .findTop30ByMonitorIdAndIdNotAndStatusOrderByCheckedAtDesc(
                        monitorId,
                        resultId,
                        MonitorStatus.UP
                )).thenReturn(history(monitor, 12));
        when(fingerprintRepository.save(
                any(MonitorFingerprint.class)
        )).thenAnswer(invocation -> invocation.getArgument(0));

        MonitorFingerprint fingerprint =
                fingerprintService.analyze(currentResult);

        assertEquals(64, fingerprint.getFingerprintHash().length());
        assertEquals(12, fingerprint.getBaselineSampleSize());
        assertFalse(fingerprint.getAnomalous());
        assertSame(fingerprint, currentResult.getFingerprint());
    }

    private List<MonitorResult> history(
            Monitor monitor,
            int count
    ) {
        List<MonitorResult> results = new ArrayList<>();

        for (int index = 0; index < count; index++) {
            results.add(MonitorResult.builder()
                    .id(UUID.randomUUID())
                    .monitor(monitor)
                    .status(MonitorStatus.UP)
                    .statusCode(200)
                    .responseTime(100L + index % 5)
                    .responseSize(1024L)
                    .build());
        }

        return results;
    }
}
