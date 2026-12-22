package com.watchcore.monitorcheck.checker;

import com.watchcore.common.exception.BadRequestException;
import com.watchcore.monitor.entity.Monitor;
import com.watchcore.monitor.enums.MonitorStatus;
import com.watchcore.monitor.enums.MonitorType;
import com.watchcore.monitorcheck.model.MonitorCheckOutcome;
import com.watchcore.monitorcheck.server.HostResolver;
import com.watchcore.monitorcheck.server.TcpConnector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.net.ConnectException;
import java.net.InetAddress;
import java.net.NoRouteToHostException;
import java.net.UnknownHostException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ServerMonitorCheckerTests {

    @Mock
    private HostResolver hostResolver;

    @Mock
    private TcpConnector tcpConnector;

    private ServerMonitorChecker checker;

    private InetAddress firstAddress;

    private InetAddress secondAddress;

    @BeforeEach
    void setUp() throws Exception {
        checker = new ServerMonitorChecker(
                hostResolver,
                tcpConnector
        );
        firstAddress = InetAddress.getByAddress(
                "server-one",
                new byte[]{10, 0, 0, 10}
        );
        secondAddress = InetAddress.getByAddress(
                "server-two",
                new byte[]{10, 0, 0, 11}
        );
    }

    @Test
    void returnsUpForFastTcpConnection() throws Exception {
        Monitor monitor = createServerMonitor();
        when(hostResolver.resolve(monitor.getHost()))
                .thenReturn(new InetAddress[]{firstAddress});
        when(tcpConnector.connect(
                eq(firstAddress),
                eq(443),
                anyInt()
        ))
                .thenReturn(42L);

        MonitorCheckOutcome outcome = checker.check(monitor);

        assertEquals(MonitorStatus.UP, outcome.getStatus());
        assertEquals(42L, outcome.getResponseTime());
        assertEquals(
                "10.0.0.10",
                outcome.getServerReachability().getResolvedIp()
        );
        assertEquals(443, outcome.getServerReachability().getPort());
    }

    @Test
    void returnsDegradedForSlowTcpConnection() throws Exception {
        Monitor monitor = createServerMonitor();
        when(hostResolver.resolve(monitor.getHost()))
                .thenReturn(new InetAddress[]{firstAddress});
        when(tcpConnector.connect(
                eq(firstAddress),
                eq(443),
                anyInt()
        ))
                .thenReturn(850L);

        MonitorCheckOutcome outcome = checker.check(monitor);

        assertEquals(MonitorStatus.DEGRADED, outcome.getStatus());
        assertEquals(850L, outcome.getResponseTime());
    }

    @Test
    void triesNextResolvedAddressAfterFirstFailure() throws Exception {
        Monitor monitor = createServerMonitor();
        when(hostResolver.resolve(monitor.getHost()))
                .thenReturn(new InetAddress[]{
                        firstAddress,
                        secondAddress
                });
        when(tcpConnector.connect(
                eq(firstAddress),
                eq(443),
                anyInt()
        )).thenThrow(new NoRouteToHostException());
        when(tcpConnector.connect(
                eq(secondAddress),
                eq(443),
                anyInt()
        )).thenReturn(30L);

        MonitorCheckOutcome outcome = checker.check(monitor);

        InOrder connectionOrder = inOrder(tcpConnector);
        connectionOrder.verify(tcpConnector)
                .connect(eq(firstAddress), eq(443), anyInt());
        connectionOrder.verify(tcpConnector)
                .connect(eq(secondAddress), eq(443), anyInt());

        assertEquals(MonitorStatus.UP, outcome.getStatus());
        assertEquals(
                "10.0.0.11",
                outcome.getServerReachability().getResolvedIp()
        );
    }

    @Test
    void returnsDownWhenConnectionIsRefused() throws Exception {
        Monitor monitor = createServerMonitor();
        when(hostResolver.resolve(monitor.getHost()))
                .thenReturn(new InetAddress[]{firstAddress});
        when(tcpConnector.connect(
                eq(firstAddress),
                eq(443),
                anyInt()
        )).thenThrow(new ConnectException("Connection refused"));

        MonitorCheckOutcome outcome = checker.check(monitor);

        assertEquals(MonitorStatus.DOWN, outcome.getStatus());
        assertEquals("CONNECTION_REFUSED", outcome.getErrorType());
        assertNotNull(outcome.getServerReachability());
    }

    @Test
    void returnsDownWhenDnsResolutionFails() throws Exception {
        Monitor monitor = createServerMonitor();
        when(hostResolver.resolve(monitor.getHost()))
                .thenThrow(new UnknownHostException());

        MonitorCheckOutcome outcome = checker.check(monitor);

        assertEquals(MonitorStatus.DOWN, outcome.getStatus());
        assertEquals("DNS_RESOLUTION_FAILED", outcome.getErrorType());
        assertNull(outcome.getServerReachability());
    }

    @Test
    void rejectsMissingPort() {
        Monitor monitor = createServerMonitor();
        monitor.setPort(null);

        assertThrows(
                BadRequestException.class,
                () -> checker.check(monitor)
        );
    }

    @Test
    void rejectsOtherMonitorTypes() {
        Monitor monitor = createServerMonitor();
        monitor.setMonitorType(MonitorType.HTTP);

        assertThrows(
                BadRequestException.class,
                () -> checker.check(monitor)
        );
    }

    private Monitor createServerMonitor() {
        return Monitor.builder()
                .name("Production Server")
                .monitorType(MonitorType.SERVER)
                .host("server.internal")
                .port(443)
                .timeout(1000)
                .status(MonitorStatus.UNKNOWN)
                .build();
    }
}
