package com.watchcore.monitorcheck.checker;

import com.watchcore.common.exception.BadRequestException;
import com.watchcore.monitor.entity.Monitor;
import com.watchcore.monitor.enums.MonitorStatus;
import com.watchcore.monitor.enums.MonitorType;
import com.watchcore.monitorcheck.model.MonitorCheckOutcome;
import com.watchcore.monitorcheck.model.ServerReachabilityData;
import com.watchcore.monitorcheck.server.HostResolver;
import com.watchcore.monitorcheck.server.TcpConnector;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.ConnectException;
import java.net.InetAddress;
import java.net.NoRouteToHostException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.time.Duration;

@Component
@RequiredArgsConstructor
public class ServerMonitorChecker implements MonitorChecker {

    private final HostResolver hostResolver;

    private final TcpConnector tcpConnector;

    @Override
    public MonitorType supportedType() {
        return MonitorType.SERVER;
    }

    @Override
    public MonitorCheckOutcome check(Monitor monitor) {
        validateMonitor(monitor);

        int timeout = monitor.getTimeout() == null
                ? 5000
                : monitor.getTimeout();
        long dnsStartTime = System.nanoTime();

        try {
            InetAddress[] addresses = hostResolver.resolve(monitor.getHost());
            long dnsLookupTime = elapsedMillis(dnsStartTime);

            return connectToFirstReachableAddress(
                    monitor,
                    addresses,
                    timeout,
                    dnsLookupTime
            );

        } catch (UnknownHostException exception) {
            return failedOutcome(
                    "DNS_RESOLUTION_FAILED",
                    "Sunucu adresi çözümlenemedi.",
                    elapsedMillis(dnsStartTime)
            );
        }
    }

    MonitorStatus determineStatus(
            long connectionTime,
            int timeout
    ) {
        if (connectionTime >= Math.round(timeout * 0.8)) {
            return MonitorStatus.DEGRADED;
        }

        return MonitorStatus.UP;
    }

    private MonitorCheckOutcome connectToFirstReachableAddress(
            Monitor monitor,
            InetAddress[] addresses,
            int timeout,
            long dnsLookupTime
    ) {
        long connectionStartTime = System.nanoTime();
        IOException lastException = null;

        for (InetAddress address : addresses) {
            int remainingTimeout = remainingTimeout(
                    connectionStartTime,
                    timeout
            );

            if (remainingTimeout <= 0) {
                return failedOutcome(
                        "CONNECTION_TIMEOUT",
                        "Sunucu bağlantısı zaman aşımına uğradı.",
                        dnsLookupTime,
                        createReachabilityData(
                                addresses,
                                monitor.getPort(),
                                elapsedMillis(connectionStartTime)
                        )
                );
            }

            try {
                long connectionTime = tcpConnector.connect(
                        address,
                        monitor.getPort(),
                        remainingTimeout
                );
                long totalConnectionTime = Math.max(
                        elapsedMillis(connectionStartTime),
                        connectionTime
                );
                MonitorStatus status = determineStatus(
                        totalConnectionTime,
                        timeout
                );

                return MonitorCheckOutcome.builder()
                        .status(status)
                        .responseTime(totalConnectionTime)
                        .dnsLookupTime(dnsLookupTime)
                        .serverReachability(
                                ServerReachabilityData.builder()
                                        .resolvedIp(address.getHostAddress())
                                        .port(monitor.getPort())
                                        .connectionTime(connectionTime)
                                        .build()
                        )
                        .build();

            } catch (IOException exception) {
                lastException = exception;
            }
        }

        return failedOutcome(
                classifyError(lastException),
                errorMessage(lastException),
                dnsLookupTime,
                createReachabilityData(
                        addresses,
                        monitor.getPort(),
                        elapsedMillis(connectionStartTime)
                )
        );
    }

    private int remainingTimeout(
            long startTime,
            int timeout
    ) {
        return timeout - Math.toIntExact(
                Math.min(elapsedMillis(startTime), Integer.MAX_VALUE)
        );
    }

    private String classifyError(IOException exception) {
        if (exception instanceof ConnectException) {
            return "CONNECTION_REFUSED";
        }

        if (exception instanceof SocketTimeoutException) {
            return "CONNECTION_TIMEOUT";
        }

        if (exception instanceof NoRouteToHostException) {
            return "NO_ROUTE_TO_HOST";
        }

        return exception == null
                ? "CONNECTION_FAILED"
                : exception.getClass().getSimpleName();
    }

    private String errorMessage(IOException exception) {
        if (exception instanceof ConnectException) {
            return "Sunucu bağlantıyı reddetti.";
        }

        if (exception instanceof SocketTimeoutException) {
            return "Sunucu bağlantısı zaman aşımına uğradı.";
        }

        if (exception instanceof NoRouteToHostException) {
            return "Sunucuya giden ağ rotası bulunamadı.";
        }

        if (exception == null
                || exception.getMessage() == null
                || exception.getMessage().isBlank()) {
            return "Sunucuya TCP bağlantısı kurulamadı.";
        }

        return exception.getMessage();
    }

    private MonitorCheckOutcome failedOutcome(
            String errorType,
            String errorMessage,
            Long dnsLookupTime
    ) {
        return failedOutcome(
                errorType,
                errorMessage,
                dnsLookupTime,
                null
        );
    }

    private MonitorCheckOutcome failedOutcome(
            String errorType,
            String errorMessage,
            Long dnsLookupTime,
            ServerReachabilityData serverReachability
    ) {
        return MonitorCheckOutcome.builder()
                .status(MonitorStatus.DOWN)
                .dnsLookupTime(dnsLookupTime)
                .errorType(errorType)
                .errorMessage(errorMessage)
                .serverReachability(serverReachability)
                .build();
    }

    private ServerReachabilityData createReachabilityData(
            InetAddress[] addresses,
            int port,
            long connectionTime
    ) {
        String resolvedIp = addresses.length == 0
                ? null
                : addresses[0].getHostAddress();

        return ServerReachabilityData.builder()
                .resolvedIp(resolvedIp)
                .port(port)
                .connectionTime(connectionTime)
                .build();
    }

    private void validateMonitor(Monitor monitor) {
        if (monitor.getMonitorType() != MonitorType.SERVER) {
            throw new BadRequestException(
                    "SERVER checker yalnızca SERVER monitor destekler."
            );
        }

        String host = monitor.getHost();

        if (host == null || host.isBlank()) {
            throw new BadRequestException(
                    "SERVER monitor için host zorunludur."
            );
        }

        if (host.startsWith("-")
                || host.chars().anyMatch(Character::isWhitespace)
                || host.contains("/")
                || host.contains("://")) {
            throw new BadRequestException(
                    "SERVER monitor için geçerli bir host giriniz."
            );
        }

        if (monitor.getPort() == null
                || monitor.getPort() < 1
                || monitor.getPort() > 65535) {
            throw new BadRequestException(
                    "SERVER monitor için geçerli bir port zorunludur."
            );
        }
    }

    private long elapsedMillis(long startTime) {
        return Duration.ofNanos(
                System.nanoTime() - startTime
        ).toMillis();
    }
}
