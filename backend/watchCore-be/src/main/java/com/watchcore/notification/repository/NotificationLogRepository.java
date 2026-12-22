package com.watchcore.notification.repository;

import com.watchcore.notification.entity.NotificationLog;
import com.watchcore.notification.enums.NotificationStatus;
import com.watchcore.notification.enums.NotificationType;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificationLogRepository extends JpaRepository<NotificationLog, UUID> {

    List<NotificationLog> findByAlertIdOrderByCreatedAtDesc(UUID alertId);

    List<NotificationLog> findByAlertMonitorUserIdOrderByCreatedAtDesc(UUID userId);

    boolean existsByDeduplicationKey(String deduplicationKey);

    Optional<NotificationLog> findFirstByAlertIdAndNotificationTypeOrderByCreatedAtDesc(
            UUID alertId,
            NotificationType notificationType
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select notification
            from NotificationLog notification
            join fetch notification.alert alert
            join fetch alert.monitor
            where notification.status in :statuses
              and notification.nextAttemptAt <= :now
            order by notification.createdAt asc
            """)
    List<NotificationLog> findDueForUpdate(
            @Param("statuses") List<NotificationStatus> statuses,
            @Param("now") LocalDateTime now,
            Pageable pageable
    );

    @Modifying
    @Query("""
            update NotificationLog notification
            set notification.status = :retryStatus,
                notification.nextAttemptAt = :now
            where notification.status = :processingStatus
              and notification.lastAttemptAt < :staleBefore
            """)
    int recoverStaleProcessing(
            @Param("processingStatus") NotificationStatus processingStatus,
            @Param("retryStatus") NotificationStatus retryStatus,
            @Param("staleBefore") LocalDateTime staleBefore,
            @Param("now") LocalDateTime now
    );
}
