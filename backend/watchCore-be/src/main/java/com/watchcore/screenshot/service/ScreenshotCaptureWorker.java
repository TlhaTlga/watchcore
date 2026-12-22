package com.watchcore.screenshot.service;

//playwright chromium açıp urlye giderek ss alma işlemlerini gerçekleştirir.
import com.microsoft.playwright.*;
import com.microsoft.playwright.options.ScreenshotType;
import com.microsoft.playwright.options.ServiceWorkerPolicy;
import com.microsoft.playwright.options.WaitUntilState;
import com.watchcore.screenshot.entity.MonitorScreenshot;
import com.watchcore.screenshot.enums.ScreenshotStatus;
import com.watchcore.screenshot.repository.MonitorScreenshotRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ScreenshotCaptureWorker {

    private final MonitorScreenshotRepository screenshotRepository;

    private final ScreenshotTargetValidator targetValidator;//hedef url güvenli mi kontrol eder.

    @Value("${watchcore.screenshot.storage-path}")
    private String storagePath;

    @Value("${watchcore.screenshot.navigation-timeout-ms}")
    private double navigationTimeoutMs;//sayfaya giderken maks bekleme süresi

    @Value("${watchcore.screenshot.settle-delay-ms}")
    private double settleDelayMs;//eksik render varsa tamamlanması için ekstra bekleme süresi

    @Async("screenshotTaskExecutor")
    public void capture(UUID screenshotId, String targetUrl) {
        MonitorScreenshot screenshot = screenshotRepository.findById(screenshotId)
                .orElse(null);

        if (screenshot == null) {
            return;
        }

        try {
            targetValidator.validate(targetUrl);

            Path storageRoot = Path.of(storagePath).toAbsolutePath().normalize();
            Files.createDirectories(storageRoot);

            String storageKey = screenshotId + ".jpg";
            Path outputPath = storageRoot.resolve(storageKey).normalize();

            if (!outputPath.startsWith(storageRoot)) {
                throw new IllegalStateException("Geçersiz screenshot dosya yolu.");
            }

            //bunu anlamadık valla yalan yok
            Map<String, String> playwrightEnvironment = new HashMap<>(System.getenv());
            playwrightEnvironment.put("PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD", "1");

            try (Playwright playwright = Playwright.create(
                    new Playwright.CreateOptions().setEnv(playwrightEnvironment)
            );
                 Browser browser = playwright.chromium().launch(
                         new BrowserType.LaunchOptions().setHeadless(true)
                 )) {
                Browser.NewContextOptions contextOptions = new Browser.NewContextOptions()
                        .setViewportSize(1365, 768)
                        .setServiceWorkers(ServiceWorkerPolicy.BLOCK);

                try (BrowserContext context = browser.newContext(contextOptions)) {
                    context.route("**/*", route -> {
                        try {
                            targetValidator.validate(route.request().url());
                            route.resume();
                        } catch (IllegalArgumentException exception) {
                            route.abort();
                        }
                    });

                    Page page = context.newPage();
                    page.navigate(
                            targetUrl,
                            new Page.NavigateOptions()
                                    .setTimeout(navigationTimeoutMs)
                                    .setWaitUntil(WaitUntilState.DOMCONTENTLOADED)
                    );
                    page.waitForTimeout(settleDelayMs);
                    page.screenshot(
                            new Page.ScreenshotOptions()
                                    .setPath(outputPath)
                                    .setType(ScreenshotType.JPEG)
                                    .setQuality(78)
                                    .setFullPage(false)
                    );
                }
            }

            screenshot.setStatus(ScreenshotStatus.READY);
            screenshot.setStorageKey(storageKey);
            screenshot.setContentType("image/jpeg");
            screenshot.setCapturedAt(LocalDateTime.now());
            screenshot.setErrorMessage(null);
        } catch (Exception exception) {
            log.warn(
                    "Screenshot capture failed. screenshotId={}, targetUrl={}, error={}",
                    screenshotId,
                    targetUrl,
                    exception.getMessage()
            );
            screenshot.setStatus(ScreenshotStatus.FAILED);
            screenshot.setErrorMessage(safeErrorMessage(exception));
        }

        screenshotRepository.save(screenshot);
    }

    private String safeErrorMessage(Exception exception) {
        String message = exception.getMessage();

        if (message == null || message.isBlank()) {
            return "Screenshot oluşturulamadı.";
        }

        return message.length() > 500 ? message.substring(0, 500) : message;
    }
}
