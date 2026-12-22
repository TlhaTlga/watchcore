package com.watchcore.aianalysis.repository;

import com.watchcore.aianalysis.entity.AiAnalysis;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface AiAnalysisRepository
        extends JpaRepository<AiAnalysis, UUID> {

    @EntityGraph(attributePaths = {
            "monitorResult",
            "monitorResult.monitor",
            "monitorResult.fingerprint"
    })
    @Query("SELECT analysis FROM AiAnalysis analysis WHERE analysis.id = :id")
    Optional<AiAnalysis> findWithContextById(UUID id);
}
