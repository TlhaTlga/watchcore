package com.watchcore.monitorcheck.checker;

import com.watchcore.common.exception.BadRequestException;
import com.watchcore.monitor.entity.Monitor;
import com.watchcore.monitor.enums.MonitorStatus;
import com.watchcore.monitor.enums.MonitorType;
import com.watchcore.monitorcheck.model.MonitorCheckOutcome;
import com.watchcore.monitorcheck.ping.PingCommandFactory;
import com.watchcore.monitorcheck.ping.PingCommandResult;
import com.watchcore.monitorcheck.ping.PingCommandRunner;
import com.watchcore.monitorcheck.ping.PingOutputParser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PingMonitorCheckerTests {

    @Mock
    private PingCommandRunner pingCommandRunner;

    @Mock
    private PingCommandFactory pingCommandFactory;

    private PingMonitorChecker checker;

    @BeforeEach
    void setUp() {
        checker = new PingMonitorChecker(
                pingCommandRunner,
                pingCommandFactory,
                new PingOutputParser()
        );
    }

    @Test
    void returnsUpWhenAllPacketsReturnQuickly() throws Exception {
        prepareCommand("""
                64 bytes from 127.0.0.1: icmp_seq=0 ttl=64 time=1.0 ms
                64 bytes from 127.0.0.1: icmp_seq=1 ttl=64 time=1.2 ms
                64 bytes from 127.0.0.1: icmp_seq=2 ttl=64 time=0.8 ms
                64 bytes from 127.0.0.1: icmp_seq=3 ttl=64 time=1.0 ms
                4 packets transmitted, 4 packets received, 0.0% packet loss
                """, 0, false);

        MonitorCheckOutcome outcome = checker.check(createPingMonitor());

        assertEquals(MonitorStatus.UP, outcome.getStatus());
        assertEquals(1L, outcome.getResponseTime());
        assertEquals(0.0, outcome.getPingMetrics().getPacketLossPercent());
        assertEquals("127.0.0.1", outcome.getPingMetrics().getResolvedIp());
    }

    @Test
    void returnsDegradedWhenAnyPacketIsLost() throws Exception {
        prepareCommand("""
                64 bytes from 127.0.0.1: icmp_seq=0 ttl=64 time=1.0 ms
                64 bytes from 127.0.0.1: icmp_seq=1 ttl=64 time=1.2 ms
                64 bytes from 127.0.0.1: icmp_seq=3 ttl=64 time=1.4 ms
                4 packets transmitted, 3 packets received, 25.0% packet loss
                """, 0, false);

        MonitorCheckOutcome outcome = checker.check(createPingMonitor());

        assertEquals(MonitorStatus.DEGRADED, outcome.getStatus());
        assertEquals(25.0, outcome.getPingMetrics().getPacketLossPercent());
    }

    @Test
    void returnsDownWhenNoPacketsReturn() throws Exception {
        prepareCommand(
                "4 packets transmitted, 0 packets received, 100.0% packet loss",
                2,
                false
        );

        MonitorCheckOutcome outcome = checker.check(createPingMonitor());

        assertEquals(MonitorStatus.DOWN, outcome.getStatus());
        assertEquals("PING_NO_REPLY", outcome.getErrorType());
    }

    @Test
    void returnsDownWhenProcessTimesOut() throws Exception {
        prepareCommand("", -1, true);

        MonitorCheckOutcome outcome = checker.check(createPingMonitor());

        assertEquals(MonitorStatus.DOWN, outcome.getStatus());
        assertEquals("PING_TIMEOUT", outcome.getErrorType());
    }

    @Test
    void rejectsUnsafeHostValue() {
        Monitor monitor = createPingMonitor();
        monitor.setHost("-c 100 localhost");

        assertThrows(
                BadRequestException.class,
                () -> checker.check(monitor)
        );
    }

    @Test
    void rejectsOtherMonitorTypes() {
        Monitor monitor = createPingMonitor();
        monitor.setMonitorType(MonitorType.HTTP);

        assertThrows(
                BadRequestException.class,
                () -> checker.check(monitor)
        );
    }

    private void prepareCommand(
            String output,
            int exitCode,
            boolean timedOut
    ) throws Exception {
        when(pingCommandFactory.create(anyString(), anyInt()))
                .thenReturn(List.of("ping", "127.0.0.1"));
        when(pingCommandRunner.run(
                any(),
                any(Duration.class)
        )).thenReturn(new PingCommandResult(
                exitCode,
                output,
                timedOut
        ));
    }

    private Monitor createPingMonitor() {
        return Monitor.builder()
                .name("Local Ping")
                .monitorType(MonitorType.PING)
                .host("127.0.0.1")
                .timeout(1000)
                .status(MonitorStatus.UNKNOWN)
                .build();
    }
}
