

//




package com.watchcore.monitor.service;

import com.watchcore.common.exception.BadRequestException;
import com.watchcore.common.exception.MonitorNotFoundException;
import com.watchcore.common.exception.UserNotFoundException;
import com.watchcore.monitor.dto.CreateMonitorRequest;
import com.watchcore.monitor.dto.MonitorResponse;
import com.watchcore.monitor.dto.UpdateMonitorRequest;
import com.watchcore.monitor.entity.Monitor;
import com.watchcore.monitor.enums.MonitorType;
import com.watchcore.monitor.repository.MonitorRepository;
import com.watchcore.user.entity.User;
import com.watchcore.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MonitorService {

    private final MonitorRepository monitorRepository;
    private final UserRepository userRepository;

    public MonitorResponse createMonitor(String userEmail, CreateMonitorRequest request) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(UserNotFoundException::new);

        validateMonitorDomain(
                request.getMonitorType(),
                request.getUrl(),
                request.getHost(),
                request.getPort()
        );

        Monitor monitor = Monitor.builder()
                .user(user)
                .name(request.getName())
                .description(request.getDescription())
                .monitorType(request.getMonitorType())
                .url(request.getUrl())
                .host(request.getHost())
                .port(request.getPort())
                .requestMethod(request.getRequestMethod())
                .expectedStatusCode(request.getExpectedStatusCode())
                .timeout(request.getTimeout())
                .checkInterval(request.getCheckInterval())
                .build();

        Monitor savedMonitor = monitorRepository.save(monitor);

        return mapToResponse(savedMonitor);
    }

    public List<MonitorResponse> getCurrentUserMonitors(String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(UserNotFoundException::new);

        return monitorRepository.findByUserId(user.getId())
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    public MonitorResponse getMonitorById(String userEmail, UUID monitorId) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(UserNotFoundException::new);

        Monitor monitor = monitorRepository.findByIdAndUserId(monitorId, user.getId())
                .orElseThrow(MonitorNotFoundException::new);

        return mapToResponse(monitor);
    }

    public MonitorResponse updateMonitor(String userEmail, UUID monitorId, UpdateMonitorRequest request) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(UserNotFoundException::new);

        Monitor monitor = monitorRepository.findByIdAndUserId(monitorId, user.getId())
                .orElseThrow(MonitorNotFoundException::new);

        if (request.getName() != null) {
            monitor.setName(request.getName());
        }

        if (request.getDescription() != null) {
            monitor.setDescription(request.getDescription());
        }

        if (request.getMonitorType() != null) {
            monitor.setMonitorType(request.getMonitorType());
        }

        if (request.getUrl() != null) {
            monitor.setUrl(request.getUrl());
        }

        if (request.getHost() != null) {
            monitor.setHost(request.getHost());
        }

        if (request.getPort() != null) {
            monitor.setPort(request.getPort());
        }

        if (request.getRequestMethod() != null) {
            monitor.setRequestMethod(request.getRequestMethod());
        }

        if (request.getExpectedStatusCode() != null) {
            monitor.setExpectedStatusCode(request.getExpectedStatusCode());
        }

        if (request.getTimeout() != null) {
            monitor.setTimeout(request.getTimeout());
        }

        if (request.getCheckInterval() != null) {
            monitor.setCheckInterval(request.getCheckInterval());
        }

        if (request.getEnabled() != null) {
            monitor.setEnabled(request.getEnabled());
        }

        validateMonitorDomain(
                monitor.getMonitorType(),
                monitor.getUrl(),
                monitor.getHost(),
                monitor.getPort()
        );

        Monitor updatedMonitor = monitorRepository.save(monitor);

        return mapToResponse(updatedMonitor);
    }

    public void deleteMonitor(String userEmail, UUID monitorId) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(UserNotFoundException::new);

        Monitor monitor = monitorRepository.findByIdAndUserId(monitorId, user.getId())
                .orElseThrow(MonitorNotFoundException::new);

        monitorRepository.delete(monitor);
    }

    private void validateMonitorDomain(
            MonitorType monitorType,
            String url,
            String host,
            Integer port
    ) {
        if (monitorType == null) {
            throw new BadRequestException("Monitor tipi boş olamaz.");
        }

        if (monitorType == MonitorType.HTTP) {
            validateHttpMonitorUrl(url);
            return;
        }

        if (monitorType == MonitorType.PING) {
            validatePingMonitorHost(host);
            return;
        }

        if (monitorType == MonitorType.SERVER) {
            validateServerMonitorTarget(host, port);
        }
    }

    private void validatePingMonitorHost(String host) {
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

    private void validateServerMonitorTarget(
            String host,
            Integer port
    ) {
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

        if (port == null || port < 1 || port > 65535) {
            throw new BadRequestException(
                    "SERVER monitor için geçerli bir port zorunludur."
            );
        }
    }

    private void validateHttpMonitorUrl(String url) {
        if (url == null || url.isBlank()) {
            throw new BadRequestException("HTTP monitor için URL zorunludur.");
        }

        try {
            URI uri = URI.create(url);

            String scheme = uri.getScheme();
            String host = uri.getHost();

            boolean validScheme =
                    "http".equalsIgnoreCase(scheme) ||
                            "https".equalsIgnoreCase(scheme);

            if (!validScheme || host == null || host.isBlank()) {
                throw new BadRequestException("Geçerli bir HTTP/HTTPS URL giriniz.");
            }

        } catch (IllegalArgumentException exception) {
            throw new BadRequestException("Geçerli bir HTTP/HTTPS URL giriniz.");
        }
    }

    private MonitorResponse mapToResponse(Monitor monitor) {
        return MonitorResponse.builder()
                .id(monitor.getId())
                .name(monitor.getName())
                .description(monitor.getDescription())
                .monitorType(monitor.getMonitorType())
                .url(monitor.getUrl())
                .host(monitor.getHost())
                .port(monitor.getPort())
                .requestMethod(monitor.getRequestMethod())
                .expectedStatusCode(monitor.getExpectedStatusCode())
                .timeout(monitor.getTimeout())
                .checkInterval(monitor.getCheckInterval())
                .enabled(monitor.getEnabled())
                .status(monitor.getStatus())
                .lastCheckedAt(monitor.getLastCheckedAt())
                .createdAt(monitor.getCreatedAt())
                .updatedAt(monitor.getUpdatedAt())
                .build();
    }
}
