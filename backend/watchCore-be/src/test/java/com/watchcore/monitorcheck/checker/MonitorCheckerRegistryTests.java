package com.watchcore.monitorcheck.checker;

import com.watchcore.common.exception.BadRequestException;
import com.watchcore.monitor.enums.MonitorType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MonitorCheckerRegistryTests {

    @Test
    void returnsCheckerRegisteredForMonitorType() {
        MonitorChecker httpChecker = mock(MonitorChecker.class);
        when(httpChecker.supportedType()).thenReturn(MonitorType.HTTP);

        MonitorCheckerRegistry registry = new MonitorCheckerRegistry(
                List.of(httpChecker)
        );

        assertSame(httpChecker, registry.getChecker(MonitorType.HTTP));
    }

    @Test
    void rejectsUnsupportedMonitorType() {
        MonitorChecker httpChecker = mock(MonitorChecker.class);
        when(httpChecker.supportedType()).thenReturn(MonitorType.HTTP);

        MonitorCheckerRegistry registry = new MonitorCheckerRegistry(
                List.of(httpChecker)
        );

        assertThrows(
                BadRequestException.class,
                () -> registry.getChecker(MonitorType.PING)
        );
    }

    @Test
    void rejectsDuplicateCheckerRegistration() {
        MonitorChecker firstChecker = mock(MonitorChecker.class);
        MonitorChecker secondChecker = mock(MonitorChecker.class);
        when(firstChecker.supportedType()).thenReturn(MonitorType.HTTP);
        when(secondChecker.supportedType()).thenReturn(MonitorType.HTTP);

        assertThrows(
                IllegalStateException.class,
                () -> new MonitorCheckerRegistry(
                        List.of(firstChecker, secondChecker)
                )
        );
    }
}
