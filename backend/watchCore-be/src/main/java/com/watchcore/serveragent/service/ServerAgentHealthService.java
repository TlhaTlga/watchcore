package com.watchcore.serveragent.service;

import com.watchcore.monitor.entity.Monitor;
import com.watchcore.monitor.enums.MonitorStatus;
import com.watchcore.monitor.enums.MonitorType;
import com.watchcore.monitorcheck.model.MonitorCheckOutcome;
import com.watchcore.serveragent.entity.ServerAgentCredential;
import com.watchcore.serveragent.repository.ServerAgentCredentialRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class ServerAgentHealthService {

    //agent heartbeat en az 120 sanşye toleransla beklenir.
    private static final long MINIMUM_STALE_SECONDS = 120;

    private final ServerAgentCredentialRepository credentialRepository;

    //erişilebilirlik durumunu agent sağlığıyla birleştirmek için kullanılır
    public MonitorCheckOutcome mergeWithReachability(
            Monitor monitor,
            MonitorCheckOutcome reachabilityOutcome
    ) {
        if (monitor.getMonitorType() != MonitorType.SERVER
                || reachabilityOutcome.getStatus() == MonitorStatus.DOWN) {
            return reachabilityOutcome;
        }

        return credentialRepository.findByMonitorId(monitor.getId())
                .map(credential -> mergeCredentialState(
                        monitor,
                        reachabilityOutcome,
                        credential
                ))
                .orElse(reachabilityOutcome);
    }

    private MonitorCheckOutcome mergeCredentialState(
            Monitor monitor,
            MonitorCheckOutcome outcome,
            ServerAgentCredential credential
    ) {
        if (isHeartbeatStale(monitor, credential)) {
            return outcome.toBuilder()
                    .status(MonitorStatus.DEGRADED)
                    .errorType("AGENT_HEARTBEAT_STALE")
                    .errorMessage(
                            "WatchCore Agent beklenen sürede metrik göndermedi."
                    )
                    .build();
        }

        if (credential.getLastStatus() == MonitorStatus.DEGRADED) {
            return outcome.toBuilder()
                    .status(MonitorStatus.DEGRADED)
                    .errorType("RESOURCE_THRESHOLD_EXCEEDED")
                    .errorMessage(
                            "Sunucu kaynaklarından biri güvenli kullanım eşiğini aştı."
                    )
                    .build();
        }

        return outcome;
    }

    private boolean isHeartbeatStale(
            Monitor monitor,
            ServerAgentCredential credential
    ) {
        if (credential.getLastSeenAt() == null) {
            return true;
        }

        //monitor check interval varsa iki katı alınır.
        //ancak hiçbir durumda 120 saniyeden kısa değil
        long configuredInterval = monitor.getCheckInterval() == null
                ? MINIMUM_STALE_SECONDS
                : monitor.getCheckInterval() * 2L;
        long staleAfterSeconds = Math.max(
                MINIMUM_STALE_SECONDS,
                configuredInterval
        );

        return credential.getLastSeenAt().isBefore(
                LocalDateTime.now().minusSeconds(staleAfterSeconds)
        );
    }
}
