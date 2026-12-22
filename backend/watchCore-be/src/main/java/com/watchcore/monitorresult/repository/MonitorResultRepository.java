package com.watchcore.monitorresult.repository;

import com.watchcore.monitorresult.entity.MonitorResult;
import com.watchcore.monitor.enums.MonitorStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MonitorResultRepository extends JpaRepository<MonitorResult, UUID> {

    List<MonitorResult> findTop10ByMonitorIdOrderByCheckedAtDesc(UUID monitorId);

    List<MonitorResult> findByMonitorIdOrderByCheckedAtDesc(UUID monitorId);

    List<MonitorResult> findTop30ByMonitorIdAndIdNotAndStatusOrderByCheckedAtDesc(
            UUID monitorId,
            UUID resultId,
            MonitorStatus status
    );

    @Query("""
            SELECT COUNT(result)
            FROM MonitorResult result
            WHERE result.monitor.user.id = :userId
              AND result.checkedAt >= :fromDate
            """)
    Long countChecksAfter(
            @Param("userId") UUID userId,
            @Param("fromDate") LocalDateTime fromDate
    );

    @Query("""
            SELECT COUNT(result)
            FROM MonitorResult result
            WHERE result.monitor.user.id = :userId
              AND result.checkedAt >= :fromDate
              AND result.status IN (com.watchcore.monitor.enums.MonitorStatus.DOWN, com.watchcore.monitor.enums.MonitorStatus.DEGRADED)
            """)
    Long countFailuresAfter(
            @Param("userId") UUID userId,
            @Param("fromDate") LocalDateTime fromDate
    );

    @Query("""
            SELECT COUNT(result)
            FROM MonitorResult result
            WHERE result.monitor.user.id = :userId
              AND result.checkedAt >= :fromDate
              AND result.status = com.watchcore.monitor.enums.MonitorStatus.DOWN
            """)
    Long countDownResultsAfter(
            @Param("userId") UUID userId,
            @Param("fromDate") LocalDateTime fromDate
    );

    @Query("""
            SELECT COUNT(result)
            FROM MonitorResult result
            WHERE result.monitor.user.id = :userId
              AND result.checkedAt >= :fromDate
              AND result.status = com.watchcore.monitor.enums.MonitorStatus.DEGRADED
            """)
    Long countDegradedResultsAfter(
            @Param("userId") UUID userId,
            @Param("fromDate") LocalDateTime fromDate
    );

    @Query("""
            SELECT AVG(result.responseTime)
            FROM MonitorResult result
            WHERE result.monitor.user.id = :userId
              AND result.checkedAt >= :fromDate
              AND result.responseTime IS NOT NULL
            """)
    Double averageResponseTimeAfter(
            @Param("userId") UUID userId,
            @Param("fromDate") LocalDateTime fromDate
    );

    @Query("""
            SELECT MAX(result.checkedAt)
            FROM MonitorResult result
            WHERE result.monitor.user.id = :userId
            """)
    Optional<LocalDateTime> findLastCheckedAtByUserId(@Param("userId") UUID userId);

    @Query("""
            SELECT COUNT(DISTINCT result.monitor.id)
            FROM MonitorResult result
            WHERE result.monitor.user.id = :userId
              AND result.sslExpireDate IS NOT NULL
              AND result.sslExpireDate BETWEEN :now AND :untilDate
            """)
    Long countSslExpiringSoon(
            @Param("userId") UUID userId,
            @Param("now") LocalDateTime now,
            @Param("untilDate") LocalDateTime untilDate
    );
}
