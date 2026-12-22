package com.watchcore.incident.repository;

import com.watchcore.incident.entity.MonitorIncident;
import com.watchcore.incident.enums.IncidentStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MonitorIncidentRepository
        extends JpaRepository<MonitorIncident, UUID> {

    Optional<MonitorIncident>
    findFirstByMonitorIdAndStatusOrderByStartedAtDesc(
            UUID monitorId,
            IncidentStatus status
    );

    @EntityGraph(attributePaths = {"monitor"})
    List<MonitorIncident>
    findByMonitorUserIdOrderByStartedAtDesc(UUID userId);

    @EntityGraph(attributePaths = {"monitor"})
    List<MonitorIncident>
    findByMonitorIdOrderByStartedAtDesc(UUID monitorId);

    @EntityGraph(attributePaths = {"monitor"})
    Optional<MonitorIncident>
    findByIdAndMonitorUserId(UUID incidentId, UUID userId);
}
