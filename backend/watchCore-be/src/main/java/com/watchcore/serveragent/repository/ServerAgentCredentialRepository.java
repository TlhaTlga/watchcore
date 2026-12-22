package com.watchcore.serveragent.repository;

import com.watchcore.serveragent.entity.ServerAgentCredential;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ServerAgentCredentialRepository
        extends JpaRepository<ServerAgentCredential, UUID> {

    Optional<ServerAgentCredential> findByMonitorId(UUID monitorId);

    Optional<ServerAgentCredential> findByTokenHash(String tokenHash);
}
