package com.watchcore.screenshot.service;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ScreenshotTargetValidatorTests {

    private final ScreenshotTargetValidator validator = new ScreenshotTargetValidator();

    @Test
    void acceptsPublicHttpAddress() {
        assertDoesNotThrow(() -> validator.validate("https://93.184.216.34"));
    }

    @Test
    void rejectsLocalhost() {
        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validate("http://localhost:8080")
        );
    }

    @Test
    void rejectsPrivateNetworkAddress() {
        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validate("http://192.168.1.20")
        );
    }

    @Test
    void rejectsUnsupportedScheme() {
        assertThrows(
                IllegalArgumentException.class,
                () -> validator.validate("file:///tmp/example.html")
        );
    }

    @Test
    void acceptsPrivateAddressWhenDevelopmentOverrideIsEnabled() {
        ReflectionTestUtils.setField(validator, "allowPrivateTargets", true);

        assertDoesNotThrow(() -> validator.validate("http://localhost:5173"));
        assertDoesNotThrow(() -> validator.validate("http://192.168.1.20"));
    }
}
