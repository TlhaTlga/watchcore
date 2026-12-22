package com.watchcore.monitor.controller;

import com.watchcore.monitor.dto.CreateMonitorRequest;
import com.watchcore.monitor.dto.UpdateMonitorRequest;
import com.watchcore.monitorresult.dto.MonitorResultResponse;
import com.watchcore.monitorresult.service.MonitorResultService;
import com.watchcore.screenshot.dto.MonitorScreenshotResponse;
import com.watchcore.screenshot.service.MonitorScreenshotService;
import com.watchcore.monitor.dto.MonitorResponse;
import com.watchcore.monitor.service.MonitorService;
import com.watchcore.monitorcheck.service.MonitorCheckOrchestrator;
import com.watchcore.monitorresult.dto.MonitorCheckResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.core.io.Resource;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

import java.util.List;
import java.util.UUID;

@RestController//sınfın http isteklerini karşılayan apı controller'ı olduğunu söyler
@RequestMapping("/api/v1/monitors")
@RequiredArgsConstructor//final olarak tanımlanmış servis alanlarını alarak arka planda çalışan bir constructor üretir.
public class MonitorController {

    private final MonitorService monitorService;
    private final MonitorCheckOrchestrator monitorCheckOrchestrator;
    private final MonitorResultService monitorResultService;

    private final MonitorScreenshotService monitorScreenshotService;

    //frontend üzerinden gelen json verisini dtoya dönüştürür. @valid ile validasyon kurallarının doğru olup olmadığını kontrol eder.
    @PostMapping
    public ResponseEntity<MonitorResponse> createMonitor(
            Authentication authentication,
           @Valid @RequestBody CreateMonitorRequest request
    ) {
        String userEmail = authentication.getName();

        MonitorResponse response = monitorService.createMonitor(userEmail, request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    //giriş yapan kullanıcının tüm monitörlerini listeler.
    @GetMapping
    public ResponseEntity<List<MonitorResponse>> getCurrentUserMonitors(
            Authentication authentication
    ) {
        String userEmail = authentication.getName();

        List<MonitorResponse> response = monitorService.getCurrentUserMonitors(userEmail);

        return ResponseEntity.ok(response);
    }


    //urldeki monitör ıd değişkenini uuidye çevirir.
    // Belirtilen idye sahip tek bir monitörü detayını getirir.
    @GetMapping("/{monitorId}")
    public ResponseEntity<MonitorResponse> getMonitorById(
            Authentication authentication,
            @PathVariable UUID monitorId
    ) {
        String userEmail = authentication.getName();

        MonitorResponse response = monitorService.getMonitorById(userEmail, monitorId);

        return ResponseEntity.ok(response);
    }

    //http put isteğini karşılar.
    @PutMapping("/{monitorId}")
    public ResponseEntity<MonitorResponse> updateMonitor(
            Authentication authentication,
            @PathVariable UUID monitorId,
           @Valid @RequestBody UpdateMonitorRequest request //güncellenecek yeni verileri alır, doğrular ve monitorService.updateMonitör metoduna gönderir.
    ) {
        String userEmail = authentication.getName();

        MonitorResponse response = monitorService.updateMonitor(userEmail, monitorId, request);

        return ResponseEntity.ok(response);
    }

    //monitör silme isteiğini karşılar.
    @DeleteMapping("/{monitorId}")
    public ResponseEntity<Void> deleteMonitor(//silme işlemi tamamlandıktan sonra geriye bir veri dönmez.
            Authentication authentication,
            @PathVariable UUID monitorId
    ) {
        String userEmail = authentication.getName();

        monitorService.deleteMonitor(userEmail, monitorId);

        return ResponseEntity.noContent().build();
    }

    //manuel kontrol isteğini karşılar
    @PostMapping("/{monitorId}/check")
    public ResponseEntity<MonitorCheckResponse> checkMonitor(
            Authentication authentication,
            @PathVariable UUID monitorId
    ) {
        String userEmail = authentication.getName();

        MonitorCheckResponse response = monitorCheckOrchestrator.checkMonitor(userEmail, monitorId);

        return ResponseEntity.ok(response);
    }
    //monitör kontrol sonuçlarını çağırır
    @GetMapping("/{monitorId}/results")
    public ResponseEntity<List<MonitorResultResponse>> getMonitorResults(
            Authentication authentication,
            @PathVariable UUID monitorId
    ) {
        String userEmail = authentication.getName();

        List<MonitorResultResponse> response = monitorResultService.getMonitorResults(userEmail, monitorId);

        return ResponseEntity.ok(response);
    }//son 10 kontrol sonucunu ekrana basar
    @GetMapping("/{monitorId}/results/latest")
    public ResponseEntity<List<MonitorResultResponse>> getLast10MonitorResults(
            Authentication authentication,
            @PathVariable UUID monitorId
    ) {
        String userEmail = authentication.getName();

        List<MonitorResultResponse> response = monitorResultService.getLast10MonitorResults(userEmail, monitorId);

        return ResponseEntity.ok(response);
    }

    //monitör durumu up ise sayfanın ssini alır
    @GetMapping("/{monitorId}/results/{resultId}/screenshot")
    public ResponseEntity<MonitorScreenshotResponse> getScreenshot(
            Authentication authentication,
            @PathVariable UUID monitorId,
            @PathVariable UUID resultId
    ) {
        MonitorScreenshotResponse response = monitorScreenshotService.getScreenshot(
                authentication.getName(),
                monitorId,
                resultId
        );

        return ResponseEntity.ok(response);
    }

    //fotoğrafı frontende döner
    @GetMapping("/{monitorId}/results/{resultId}/screenshot/image")
    public ResponseEntity<Resource> getScreenshotImage(
            Authentication authentication,
            @PathVariable UUID monitorId,
            @PathVariable UUID resultId
    ) {
        MonitorScreenshotService.ScreenshotFile screenshot =
                monitorScreenshotService.getScreenshotFile(
                        authentication.getName(),
                        monitorId,
                        resultId
                );

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.parseMediaType(screenshot.contentType()))
                .body(screenshot.resource());
    }
}
