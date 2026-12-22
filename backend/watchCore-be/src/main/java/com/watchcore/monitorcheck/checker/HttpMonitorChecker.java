package com.watchcore.monitorcheck.checker;

import com.watchcore.common.exception.BadRequestException;
import com.watchcore.monitor.entity.Monitor;
import com.watchcore.monitor.enums.MonitorStatus;
import com.watchcore.monitor.enums.MonitorType;
import com.watchcore.monitorcheck.model.MonitorCheckOutcome;
import com.watchcore.monitorcheck.model.SslInspectionData;
import com.watchcore.monitorcheck.ssl.SslInspector;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@Component//spring bu sınıfın bir bean oluşturularak yönettiğini belirtir.
@RequiredArgsConstructor//final değişkenli fieldlerin arka planda bir consturctor oluşturarak kullanılmasını sağlar.
public class HttpMonitorChecker implements MonitorChecker {

    private static final long SSL_EXPIRY_WARNING_DAYS = 30;

    private final SslInspector sslInspector;

    @Override//Monitorchecker sınıfında tanımlanmış olan metodun içi burada doldurulur.
    //dönüş tipi olarak MonitorType döner.
    public MonitorType supportedType() {
        return MonitorType.HTTP;
    }

    @Override//başarılı başarısız kontrol durumunu döner
    public MonitorCheckOutcome check(Monitor monitor) {
        validateMonitor(monitor);//monitor içindeki url kontrolü


        //ssl sertifika denetimi
        long startTime = System.currentTimeMillis();
        SslInspectionData sslInspection = sslInspector.inspect(
                monitor.getUrl(),//kontrol edilecek site urlsi
                monitor.getTimeout()
        );

        //inceleme nesnesinin dolu gelip gelmediğini kontrol eder
        //!= kullandıldı çünkü Boolean null değerini alabilir. boolean alaaz
        //bu sayede null gelse bile kod patlamaz false basılır
        if (sslInspection != null
                && !Boolean.TRUE.equals(sslInspection.getValid())) {
            return sslFailureOutcome(
                    sslInspection,
                    startTime
            );
        }

        try {
            HttpClient httpClient = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofMillis(monitor.getTimeout()))
                    .followRedirects(HttpClient.Redirect.NORMAL)
                    .build();

            HttpResponse<String> response = httpClient.send(
                    buildHttpRequest(monitor),
                    HttpResponse.BodyHandlers.ofString()
            );


            //rtt süresini hesaplar
            long responseTime = System.currentTimeMillis() - startTime;
            MonitorStatus baseStatus = determineStatus(
                    response.statusCode(),
                    monitor.getExpectedStatusCode(),
                    responseTime,
                    monitor.getTimeout()
            );
            MonitorStatus finalStatus = applySslStatus(
                    baseStatus,
                    sslInspection
            );
            //ssl sertifikasının yakın zamanda dolup dolmadığının kontrolünü sağlar.
            boolean sslExpiringSoon = isSslExpiringSoon(
                    sslInspection
            );

            return MonitorCheckOutcome.builder()
                    .status(finalStatus)
                    .statusCode(response.statusCode())
                    .responseTime(responseTime)
                    .responseSize((long) response.body().length())
                    .sslValid(sslInspection == null
                            ? null
                            : sslInspection.getValid())
                    .sslExpireDate(sslInspection == null
                            ? null
                            : sslInspection.getValidUntil())
                    .dnsLookupTime(null)
                    .errorType(sslExpiringSoon
                            && baseStatus != MonitorStatus.DOWN
                            ? "SSL_EXPIRING_SOON"
                            : null)
                    .errorMessage(sslExpiringSoon
                            && baseStatus != MonitorStatus.DOWN
                            ? "SSL sertifikasının süresi 30 gün içinde sona erecek."
                            : null)
                    .sslInspection(sslInspection)
                    .build();

        } catch (IOException exception) {
            return failedOutcome(
                    exception,
                    startTime,
                    sslInspection
            );
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return failedOutcome(
                    exception,
                    startTime,
                    sslInspection
            );
        }
    }


    //monitörden gelen veriler ışığında sitenin durumuna karar verir.
    MonitorStatus determineStatus(
            Integer actualStatusCode,
            Integer expectedStatusCode,
            Long responseTime,
            Integer timeout
    ) {
        if (!actualStatusCode.equals(expectedStatusCode)) {
            return MonitorStatus.DOWN;
        }

        //performans eşiği olarak eşik değerin %80i alınır
        long degradedThreshold = Math.round(timeout * 0.8);

        if (responseTime >= degradedThreshold) {
            return MonitorStatus.DEGRADED;
        }

        return MonitorStatus.UP;
    }

    MonitorStatus applySslStatus(
            MonitorStatus baseStatus,
            SslInspectionData sslInspection
    ) {
        if (sslInspection == null) {
            return baseStatus;
        }

        //ssl denetimi başarısızsa durum kodu 200 olsa bile site down geçilir
        if (!Boolean.TRUE.equals(sslInspection.getValid())) {
            return MonitorStatus.DOWN;
        }

        //monitor down ancak ssl sertifikasının bitiş tarihi yakınsa site performans uyarısı verir.
        if (baseStatus != MonitorStatus.DOWN
                && isSslExpiringSoon(sslInspection)) {
            return MonitorStatus.DEGRADED;
        }

        return baseStatus;
    }

    //monitör tipi http mi kontrol eder.
    private void validateMonitor(Monitor monitor) {
        if (monitor.getMonitorType() != MonitorType.HTTP) {
            throw new BadRequestException("HTTP checker yalnızca HTTP monitor destekler.");
        }


        if (monitor.getUrl() == null || monitor.getUrl().isBlank()) {
            throw new BadRequestException("HTTP monitor için URL zorunludur.");
        }
    }


    //istek metodu boşsa varsayılan olarak get yapar
    private HttpRequest buildHttpRequest(Monitor monitor) {
        String requestMethod = monitor.getRequestMethod();

        if (requestMethod == null || requestMethod.isBlank()) {
            requestMethod = "GET";
        }

        return HttpRequest.newBuilder()
                .uri(URI.create(monitor.getUrl()))
                .timeout(Duration.ofMillis(monitor.getTimeout()))
                .method(requestMethod, HttpRequest.BodyPublishers.noBody())
                .build();
    }

    //hata alındığında dbye kaydetmek üzere dto nesnesi üretirler.
    private MonitorCheckOutcome failedOutcome(
            Exception exception,
            long startTime,
            SslInspectionData sslInspection
    ) {
        return MonitorCheckOutcome.builder()
                .status(MonitorStatus.DOWN)
                .statusCode(null)
                .responseTime(System.currentTimeMillis() - startTime)
                .responseSize(null)
                .sslValid(sslInspection == null
                        ? null
                        : sslInspection.getValid())
                .sslExpireDate(sslInspection == null
                        ? null
                        : sslInspection.getValidUntil())
                .dnsLookupTime(null)
                .errorType(exception.getClass().getSimpleName())
                .errorMessage(exception.getMessage())
                .sslInspection(sslInspection)
                .build();
    }

    //ssl hatası alındığında dbye kaydetmek için dto nesnesi üretir.
    private MonitorCheckOutcome sslFailureOutcome(
            SslInspectionData sslInspection,
            long startTime
    ) {
        return MonitorCheckOutcome.builder()
                .status(MonitorStatus.DOWN)
                .responseTime(
                        System.currentTimeMillis() - startTime
                )
                .sslValid(false)
                .sslExpireDate(sslInspection.getValidUntil())
                .errorType(sslInspection.getErrorType())
                .errorMessage(sslInspection.getErrorMessage())
                .sslInspection(sslInspection)
                .build();
    }


    private boolean isSslExpiringSoon(
            SslInspectionData sslInspection
    ) {
        return sslInspection != null
                && sslInspection.getDaysRemaining() != null
                && sslInspection.getDaysRemaining() >= 0
                && sslInspection.getDaysRemaining()
                <= SSL_EXPIRY_WARNING_DAYS;
    }
}
