package com.watchcore.aianalysis.provider;

import com.watchcore.aianalysis.model.AiExplanation;
import com.watchcore.aianalysis.model.AiExplanationContext;

import java.util.Optional;

public interface AiExplanationProvider {

    boolean isAvailable();

    Optional<AiExplanation> explain(AiExplanationContext context);
}
