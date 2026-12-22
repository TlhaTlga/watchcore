package com.watchcore.screenshot.repository;

import com.watchcore.screenshot.entity.MonitorScreenshot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MonitorScreenshotRepository extends JpaRepository<MonitorScreenshot, UUID> {

    @Query("""
            SELECT screenshot
            FROM MonitorScreenshot screenshot
            JOIN FETCH screenshot.monitorResult result
            JOIN FETCH result.monitor monitor
            JOIN FETCH monitor.user user
            WHERE result.id = :resultId
              AND monitor.id = :monitorId
              AND user.email = :userEmail
            """)
    Optional<MonitorScreenshot> findOwnedScreenshot(
            @Param("userEmail") String userEmail,
            @Param("monitorId") UUID monitorId,
            @Param("resultId") UUID resultId
    );

    List<MonitorScreenshot> findByCreatedAtBefore(LocalDateTime cutoff);
}
