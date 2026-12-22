package com.watchcore.alert.repository;

import com.watchcore.alert.entity.Alert;
import com.watchcore.alert.enums.AlertStatus;
import com.watchcore.alert.enums.AlertType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AlertRepository extends JpaRepository<Alert, UUID> {

    List<Alert> findByMonitorUserIdOrderByOpenedAtDesc(UUID userId);

    List<Alert> findByMonitorIdOrderByOpenedAtDesc(UUID monitorId);

    Optional<Alert> findByIdAndMonitorUserId(UUID alertId, UUID userId);

    Optional<Alert> findFirstByMonitorIdAndStatusOrderByOpenedAtDesc(UUID monitorId, AlertStatus status);

    Optional<Alert> findFirstByMonitorIdAndAlertTypeAndStatusOrderByOpenedAtDesc(
            UUID monitorId,
            AlertType alertType,
            AlertStatus status
    );
}