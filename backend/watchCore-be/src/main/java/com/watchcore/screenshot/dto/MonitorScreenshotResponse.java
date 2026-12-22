package com.watchcore.screenshot.dto;

import com.watchcore.screenshot.enums.ScreenshotStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Builder
public class MonitorScreenshotResponse {

    private UUID resultId;

    private ScreenshotStatus status;

    private String imagePath;

    private String errorMessage;

    private LocalDateTime capturedAt;
}
