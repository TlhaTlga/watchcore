

//yapay zeka servisinin yaptığı analiz sonuçlarını uygulamanın diğer bölümlerine taşımasını sağlar  taşınmasını sağlar



package com.watchcore.aianalysis.dto;


import com.watchcore.aianalysis.enums.AiAnalysisStatus;
import com.watchcore.aianalysis.enums.AiPriority;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Builder
public class AiAnalysisResponse {

    //analiz sonucunda çıkan metrikler

    private AiAnalysisStatus status;

    private String problem;

    private String possibleReason;

    private String recommendation;

    private AiPriority priority;

    private BigDecimal confidenceScore;

    private String aiModel;

    private String errorMessage;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
