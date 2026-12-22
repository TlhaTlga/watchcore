package com.watchcore.aianalysis.service;

import com.watchcore.aianalysis.enums.AiPriority;
import com.watchcore.monitor.enums.MonitorStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AiPriorityResolverTests {

    @Test
    void keepsPriorityDeterministic() {
        assertEquals(
                AiPriority.CRITICAL,
                AiPriorityResolver.resolve(MonitorStatus.DOWN, 3.6)
        );
        assertEquals(
                AiPriority.HIGH,
                AiPriorityResolver.resolve(MonitorStatus.DEGRADED, 3.6)
        );
        assertEquals(
                AiPriority.MEDIUM,
                AiPriorityResolver.resolve(MonitorStatus.UP, 5.2)
        );
        assertEquals(
                AiPriority.LOW,
                AiPriorityResolver.resolve(MonitorStatus.UP, 3.7)
        );
    }
}
