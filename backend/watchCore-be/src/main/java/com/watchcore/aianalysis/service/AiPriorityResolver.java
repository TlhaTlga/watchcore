package com.watchcore.aianalysis.service;

import com.watchcore.aianalysis.enums.AiPriority;
import com.watchcore.monitor.enums.MonitorStatus;

public final class AiPriorityResolver {

    private AiPriorityResolver() {
    }

    public static AiPriority resolve(
            MonitorStatus status,
            double anomalyScore
    ) {
        if (status == MonitorStatus.DOWN) {
            return AiPriority.CRITICAL;
        }

        if (status == MonitorStatus.DEGRADED || anomalyScore >= 7.0) {
            return AiPriority.HIGH;
        }

        if (anomalyScore >= 5.0) {
            return AiPriority.MEDIUM;
        }

        return AiPriority.LOW;
    }
}
