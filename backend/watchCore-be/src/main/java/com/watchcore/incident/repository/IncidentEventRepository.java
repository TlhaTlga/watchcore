package com.watchcore.incident.repository;

import com.watchcore.incident.entity.IncidentEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface IncidentEventRepository
        extends JpaRepository<IncidentEvent, UUID> {

    boolean existsByMonitorResultId(UUID monitorResultId);

    List<IncidentEvent> findByIncidentIdOrderByObservedAtAsc(
            UUID incidentId
    );
}
