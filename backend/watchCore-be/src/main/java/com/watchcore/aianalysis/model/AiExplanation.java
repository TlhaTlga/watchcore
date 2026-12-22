package com.watchcore.aianalysis.model;

import java.math.BigDecimal;

public record AiExplanation(
        String problem,
        String possibleReason,
        String recommendation,
        BigDecimal confidenceScore,
        String model
) {
}
