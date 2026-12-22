package com.watchcore.fingerprint.repository;

import com.watchcore.fingerprint.entity.MonitorFingerprint;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface MonitorFingerprintRepository
        extends JpaRepository<MonitorFingerprint, UUID> {
}
