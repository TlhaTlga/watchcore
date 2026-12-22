package com.watchcore.screenshot.service;

import com.watchcore.common.exception.MonitorNotFoundException;
import com.watchcore.monitorresult.entity.MonitorResult;
import com.watchcore.screenshot.dto.MonitorScreenshotResponse;
import com.watchcore.screenshot.entity.MonitorScreenshot;
import com.watchcore.screenshot.enums.ScreenshotStatus;
import com.watchcore.screenshot.repository.MonitorScreenshotRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MonitorScreenshotService {

    private final MonitorScreenshotRepository screenshotRepository;

    private final ScreenshotCaptureWorker captureWorker;

    @Value("${watchcore.screenshot.storage-path}")//app.yml içindeki config değerleri
    private String storagePath;//dosyalar bu klasörde saklanır

    @Value("${watchcore.screenshot.retention-days}")
    private long retentionDays;

    public ScreenshotStatus requestCapture(MonitorResult result, String targetUrl) {
        MonitorScreenshot screenshot = MonitorScreenshot.builder()
                .monitorResult(result)
                .status(ScreenshotStatus.PROCESSING)//kayıt defeault oalrak proccesing durumunda oluşturulur.
                .build();

        MonitorScreenshot savedScreenshot = screenshotRepository.save(screenshot);

        try {
            captureWorker.capture(savedScreenshot.getId(), targetUrl);
        } catch (RuntimeException exception) {
            savedScreenshot.setStatus(ScreenshotStatus.FAILED);
            savedScreenshot.setErrorMessage("Screenshot kuyruğu şu anda dolu.");
            screenshotRepository.save(savedScreenshot);
        }

        return savedScreenshot.getStatus();
    }

    public MonitorScreenshotResponse getScreenshot(
            String userEmail,
            UUID monitorId,
            UUID resultId
    ) {
        MonitorScreenshot screenshot = findOwnedScreenshot(userEmail, monitorId, resultId);
        return mapToResponse(screenshot, monitorId, resultId);
    }

    public ScreenshotFile getScreenshotFile(
            String userEmail,
            UUID monitorId,
            UUID resultId
    ) {
        MonitorScreenshot screenshot = findOwnedScreenshot(userEmail, monitorId, resultId);

        if (screenshot.getStatus() != ScreenshotStatus.READY
                || screenshot.getStorageKey() == null) {
            throw new IllegalStateException("Screenshot henüz hazır değil.");
        }

        try {
            Path storageRoot = Path.of(storagePath).toAbsolutePath().normalize();
            Path filePath = storageRoot.resolve(screenshot.getStorageKey()).normalize();

            if (!filePath.startsWith(storageRoot) || !Files.isRegularFile(filePath)) {
                throw new IllegalStateException("Screenshot dosyası bulunamadı.");
            }

            Resource resource = new UrlResource(filePath.toUri());
            return new ScreenshotFile(resource, screenshot.getContentType());
        } catch (MalformedURLException exception) {
            throw new IllegalStateException("Screenshot dosyası okunamadı.", exception);
        }
    }

    @Scheduled(cron = "0 20 3 * * *")
    public void deleteExpiredScreenshots() {
        LocalDateTime cutoff = LocalDateTime.now().minusDays(retentionDays);

        for (MonitorScreenshot screenshot : screenshotRepository.findByCreatedAtBefore(cutoff)) {
            deleteStoredFile(screenshot.getStorageKey());
            screenshotRepository.delete(screenshot);
        }
    }

    private MonitorScreenshot findOwnedScreenshot(
            String userEmail,
            UUID monitorId,
            UUID resultId
    ) {
        return screenshotRepository
                .findOwnedScreenshot(userEmail, monitorId, resultId)
                .orElseThrow(MonitorNotFoundException::new);
    }

    private MonitorScreenshotResponse mapToResponse(
            MonitorScreenshot screenshot,
            UUID monitorId,
            UUID resultId
    ) {
        String imagePath = screenshot.getStatus() == ScreenshotStatus.READY
                ? "/monitors/%s/results/%s/screenshot/image".formatted(monitorId, resultId)
                : null;

        return MonitorScreenshotResponse.builder()
                .resultId(resultId)
                .status(screenshot.getStatus())
                .imagePath(imagePath)
                .errorMessage(screenshot.getErrorMessage())
                .capturedAt(screenshot.getCapturedAt())
                .build();
    }

    private void deleteStoredFile(String storageKey) {
        if (storageKey == null || storageKey.isBlank()) {
            return;
        }

        try {
            Path storageRoot = Path.of(storagePath).toAbsolutePath().normalize();
            Path filePath = storageRoot.resolve(storageKey).normalize();

            if (filePath.startsWith(storageRoot)) {
                Files.deleteIfExists(filePath);
            }
        } catch (Exception ignored) {
        }
    }

    public record ScreenshotFile(Resource resource, String contentType) {
    }
}
