package com.watchcore.monitorcheck.checker;

import com.watchcore.common.exception.BadRequestException;
import com.watchcore.monitor.entity.Monitor;
import com.watchcore.monitor.enums.MonitorStatus;
import com.watchcore.monitor.enums.MonitorType;
import com.watchcore.monitorcheck.model.SslInspectionData;
import com.watchcore.monitorcheck.ssl.SslInspector;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

class HttpMonitorCheckerTests {

    private final HttpMonitorChecker checker =
            new HttpMonitorChecker(mock(SslInspector.class));

    @Test
    void marksUnexpectedStatusCodeAsDown() {
        MonitorStatus status = checker.determineStatus(
                503,
                200,
                120L,
                5000
        );

        assertEquals(MonitorStatus.DOWN, status);
    }

    @Test
    void marksSlowSuccessfulResponseAsDegraded() {
        MonitorStatus status = checker.determineStatus(
                200,
                200,
                4000L,
                5000
        );

        assertEquals(MonitorStatus.DEGRADED, status);
    }

    @Test
    void marksExpectedFastResponseAsUp() {
        MonitorStatus status = checker.determineStatus(
                200,
                200,
                250L,
                5000
        );

        assertEquals(MonitorStatus.UP, status);
    }

    @Test
    void rejectsNonHttpMonitor() {
        Monitor monitor = Monitor.builder()
                .monitorType(MonitorType.PING)
                .host("example.com")
                .timeout(5000)
                .build();

        assertThrows(BadRequestException.class, () -> checker.check(monitor));
    }

    @Test
    void marksInvalidSslAsDown() {
        MonitorStatus status = checker.applySslStatus(
                MonitorStatus.UP,
                SslInspectionData.builder()
                        .valid(false)
                        .daysRemaining(120L)
                        .build()
        );

        assertEquals(MonitorStatus.DOWN, status);
    }

    @Test
    void marksExpiringSslAsDegraded() {
        MonitorStatus status = checker.applySslStatus(
                MonitorStatus.UP,
                SslInspectionData.builder()
                        .valid(true)
                        .daysRemaining(15L)
                        .build()
        );

        assertEquals(MonitorStatus.DEGRADED, status);
    }

    @Test
    void keepsHttpDownWhenSslIsExpiring() {
        MonitorStatus status = checker.applySslStatus(
                MonitorStatus.DOWN,
                SslInspectionData.builder()
                        .valid(true)
                        .daysRemaining(15L)
                        .build()
        );

        assertEquals(MonitorStatus.DOWN, status);
    }
}
