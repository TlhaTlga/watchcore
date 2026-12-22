
//kullanıcının monitor sahibi olduğunu kontrol eder.
//monitor tipinin server olduğundan emin olur.
//agent token üretir
//token'ın hashini dbye kaydeder
//agent status bilgisini döndürüyor
//agent tokeni revoke ediyor




package com.watchcore.serveragent.service;

import com.watchcore.common.exception.BadRequestException;
import com.watchcore.common.exception.MonitorNotFoundException;
import com.watchcore.common.exception.UserNotFoundException;
import com.watchcore.monitor.entity.Monitor;
import com.watchcore.monitor.enums.MonitorType;
import com.watchcore.monitor.repository.MonitorRepository;
import com.watchcore.serveragent.dto.AgentStatusResponse;
import com.watchcore.serveragent.dto.AgentTokenResponse;
import com.watchcore.serveragent.entity.ServerAgentCredential;
import com.watchcore.serveragent.repository.ServerAgentCredentialRepository;
import com.watchcore.serveragent.security.AgentTokenService;
import com.watchcore.user.entity.User;
import com.watchcore.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ServerAgentCredentialService {

    private static final String METRICS_PATH = "/api/v1/agent/metrics";

    private final UserRepository userRepository;

    private final MonitorRepository monitorRepository;

    private final ServerAgentCredentialRepository credentialRepository;

    private final AgentTokenService agentTokenService;

    @Transactional//bu metotta db yazma işlemi olduğunu belirtir
    public AgentTokenResponse provision(
            String userEmail,
            UUID monitorId
    ) {
        Monitor monitor = findOwnedServerMonitor(userEmail, monitorId);
        String token = agentTokenService.generateToken();
        ServerAgentCredential credential = credentialRepository
                .findByMonitorId(monitorId)
                .orElseGet(() -> ServerAgentCredential.builder()
                        .monitor(monitor)
                        .build());

        credential.setTokenHash(agentTokenService.hash(token));
        credential.setLastSeenAt(null);
        credential.setLastStatus(null);
        credentialRepository.save(credential);

        return AgentTokenResponse.builder()
                .monitorId(monitorId)
                .token(token)
                .metricsPath(METRICS_PATH)
                .build();
    }

    @Transactional(readOnly = true)
    public AgentStatusResponse getStatus(
            String userEmail,
            UUID monitorId
    ) {
        findOwnedServerMonitor(userEmail, monitorId);

        return credentialRepository.findByMonitorId(monitorId)
                .map(credential -> AgentStatusResponse.builder()
                        .monitorId(monitorId)
                        .configured(true)
                        .lastSeenAt(credential.getLastSeenAt())
                        .lastStatus(credential.getLastStatus())
                        .build())
                .orElseGet(() -> AgentStatusResponse.builder()
                        .monitorId(monitorId)
                        .configured(false)
                        .build());
    }

    @Transactional
    public void revoke(
            String userEmail,
            UUID monitorId
    ) {
        findOwnedServerMonitor(userEmail, monitorId);
        credentialRepository.findByMonitorId(monitorId)
                .ifPresent(credentialRepository::delete);
    }


    private Monitor findOwnedServerMonitor(
            String userEmail,
            UUID monitorId
    ) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(UserNotFoundException::new);
        Monitor monitor = monitorRepository.findByIdAndUserId(
                        monitorId,
                        user.getId()
                )
                .orElseThrow(MonitorNotFoundException::new);

        if (monitor.getMonitorType() != MonitorType.SERVER) {
            throw new BadRequestException(
                    "Agent yalnızca SERVER monitor için yapılandırılabilir."
            );
        }

        return monitor;
    }
}
