package com.watchcore.monitorcheck.checker;

import com.watchcore.common.exception.BadRequestException;
import com.watchcore.monitor.entity.Monitor;
import com.watchcore.monitor.enums.MonitorStatus;
import com.watchcore.monitor.enums.MonitorType;
import com.watchcore.monitorcheck.model.MonitorCheckOutcome;
import com.watchcore.monitorcheck.model.PingMetricsData;
import com.watchcore.monitorcheck.ping.PingCommandFactory;
import com.watchcore.monitorcheck.ping.PingCommandResult;
import com.watchcore.monitorcheck.ping.PingCommandRunner;
import com.watchcore.monitorcheck.ping.PingOutputParser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.net.InetAddress;
import java.time.Duration;
import java.util.List;

@Component
@RequiredArgsConstructor
public class PingMonitorChecker implements MonitorChecker {

    private static final int PROCESS_TIMEOUT_BUFFER_MILLIS = 5000;

    private final PingCommandRunner pingCommandRunner;

    private final PingCommandFactory pingCommandFactory;

    private final PingOutputParser pingOutputParser;

    @Override
    public MonitorType supportedType() {
        return MonitorType.PING;
    }

    @Override
    public MonitorCheckOutcome check(Monitor monitor) {
        validateMonitor(monitor);

        int timeout = monitor.getTimeout() == null
                ? 5000
                : monitor.getTimeout();
        long dnsStartTime = System.nanoTime();

        try {
            InetAddress address = InetAddress.getByName(monitor.getHost());
            long dnsLookupTime = elapsedMillis(dnsStartTime);
            String resolvedIp = address.getHostAddress();
            List<String> command = pingCommandFactory.create(
                    resolvedIp,
                    timeout
            );
            PingCommandResult commandResult = pingCommandRunner.run(
                    command,
                    Duration.ofMillis(timeout + PROCESS_TIMEOUT_BUFFER_MILLIS)
            );

            if (commandResult.timedOut()) {
                return failedOutcome(
                        "PING_TIMEOUT",
                        "PING işlemi zaman aşımına uğradı.",
                        dnsLookupTime,
                        null
                );
            }

            PingMetricsData metrics = pingOutputParser.parse(
                    commandResult.output(),
                    resolvedIp
            );
            MonitorStatus status = determineStatus(metrics, timeout);

            return MonitorCheckOutcome.builder()
                    .status(status)
                    .responseTime(metrics.getAvgRtt() == null
                            ? null
                            : Math.round(metrics.getAvgRtt()))
                    .dnsLookupTime(dnsLookupTime)
                    .errorType(status == MonitorStatus.DOWN
                            ? "PING_NO_REPLY"
                            : null)
                    .errorMessage(status == MonitorStatus.DOWN
                            ? "Hedeften PING yanıtı alınamadı."
                            : null)
                    .pingMetrics(metrics)
                    .build();

        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return failedOutcome(
                    exception.getClass().getSimpleName(),
                    "PING kontrolü kesintiye uğradı.",
                    elapsedMillis(dnsStartTime),
                    null
            );
        } catch (Exception exception) {
            return failedOutcome(
                    exception.getClass().getSimpleName(),
                    exception.getMessage(),
                    elapsedMillis(dnsStartTime),
                    null
            );
        }
    }

    MonitorStatus determineStatus(
            PingMetricsData metrics,
            int timeout
    ) {
        if (metrics.getPacketsReceived() == null
                || metrics.getPacketsReceived() == 0) {
            return MonitorStatus.DOWN;
        }

        double degradedRttThreshold = timeout * 0.8;

        if (metrics.getPacketLossPercent() != null
                && metrics.getPacketLossPercent() > 0) {
            return MonitorStatus.DEGRADED;
        }

        if (metrics.getAvgRtt() != null
                && metrics.getAvgRtt() >= degradedRttThreshold) {
            return MonitorStatus.DEGRADED;
        }

        return MonitorStatus.UP;
    }

    private void validateMonitor(Monitor monitor) {
        if (monitor.getMonitorType() != MonitorType.PING) {
            throw new BadRequestException(
                    "PING checker yalnızca PING monitor destekler."
            );
        }

        String host = monitor.getHost();

        if (host == null || host.isBlank()) {
            throw new BadRequestException(
                    "PING monitor için host zorunludur."
            );
        }

        if (host.startsWith("-")
                || host.chars().anyMatch(Character::isWhitespace)
                || host.contains("/")
                || host.contains("://")) {
            throw new BadRequestException(
                    "PING monitor için geçerli bir host giriniz."
            );
        }
    }

    private MonitorCheckOutcome failedOutcome(
            String errorType,
            String errorMessage,
            Long dnsLookupTime,
            PingMetricsData metrics
    ) {
        return MonitorCheckOutcome.builder()
                .status(MonitorStatus.DOWN)
                .dnsLookupTime(dnsLookupTime)
                .errorType(errorType)
                .errorMessage(errorMessage)
                .pingMetrics(metrics)
                .build();
    }

    private long elapsedMillis(long startTime) {
        return Duration.ofNanos(
                System.nanoTime() - startTime
        ).toMillis();
    }
}
