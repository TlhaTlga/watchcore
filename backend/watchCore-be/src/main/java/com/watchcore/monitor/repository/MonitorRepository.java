package com.watchcore.monitor.repository;

import com.watchcore.monitor.entity.Monitor;
import com.watchcore.monitor.enums.MonitorType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

public interface MonitorRepository extends JpaRepository<Monitor, UUID> {

    List<Monitor> findByUserId(UUID userId);

    Optional<Monitor> findByIdAndUserId(UUID monitorId, UUID userId);

    boolean existsByIdAndUserId(UUID monitorId, UUID userId);

    List<Monitor> findByEnabledTrue();

    List<Monitor> findByEnabledTrueAndMonitorType(MonitorType monitorType);

    List<Monitor> findByEnabledTrueAndMonitorTypeIn(
            Collection<MonitorType> monitorTypes
    );
}
