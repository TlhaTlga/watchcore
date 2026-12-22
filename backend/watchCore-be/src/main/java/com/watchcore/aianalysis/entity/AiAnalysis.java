
//yapay zeka analiz sonuçlarını kalıcı olarka database'e kaydetme işlemlerini yürütür.



package com.watchcore.aianalysis.entity;

import com.watchcore.aianalysis.enums.AiAnalysisStatus;
import com.watchcore.aianalysis.enums.AiPriority;
import com.watchcore.monitorresult.entity.MonitorResult;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "ai_analysis")
public class AiAnalysis {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    //benzersiz bir kimlik atar

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "monitor_result_id",
            nullable = false,
            unique = true
    )
    private MonitorResult monitorResult;
    //analizin izleme sistemi ürettiği sonuç değerleri üzerinde çalışır.

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private AiAnalysisStatus status; //sonuçlar enum class üzerine rakam olarak değil "status" metni olarak aktarır

    @Column(name = "problem", columnDefinition = "TEXT")
    private String problem; // varsayılan kısıtlı karakter alanı yerine daha uzun karakter girişine izin veren text veri tipini açar.

    @Column(name = "possible_reason", columnDefinition = "TEXT")
    private String possibleReason;

    @Column(name = "recommendation", columnDefinition = "TEXT")
    private String recommendation;

    @Enumerated(EnumType.STRING)
    @Column(name = "priority", length = 20)
    private AiPriority priority;

    @Column(name = "confidence_score", precision = 5, scale = 4)
    private BigDecimal confidenceScore; // güvenilirlik skoru

    @Column(name = "ai_model", length = 100)
    private String aiModel; //

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    public void prePersist() {
        if (status == null) {
            status = AiAnalysisStatus.PROCESSING;
        }
    }
}
