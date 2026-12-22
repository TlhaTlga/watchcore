

//izleme sonuçlarından anomali tespiti için öznitelik çıkartan component bileşenidir

package com.watchcore.fingerprint.service;

import com.watchcore.monitorresult.entity.MonitorResult;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

@Component//doğrudan iş mantığı yürütmez yalnızca öznitelik çıkartır.
public class MonitorFeatureExtractor {

    public Map<String, Double> extract(MonitorResult result) {
        Map<String, Double> features = new LinkedHashMap<>();//linked yapısı ekleme sırasını korur loglama ve debug sırasında kolaylık sağlar

        put(features, "responseTimeMs", result.getResponseTime());
        put(features, "responseSizeBytes", result.getResponseSize());
        put(features, "dnsLookupTimeMs", result.getDnsLookupTime());
        put(features, "httpStatusCode", result.getStatusCode());

        if (result.getPingMetric() != null) {
            put(features, "pingPacketLossPercent",
                    result.getPingMetric().getPacketLossPercent());
            put(features, "pingMinRttMs",
                    result.getPingMetric().getMinRtt());
            put(features, "pingAvgRttMs",
                    result.getPingMetric().getAvgRtt());
            put(features, "pingMaxRttMs",
                    result.getPingMetric().getMaxRtt());
            put(features, "pingJitterMs",
                    result.getPingMetric().getJitter());
        }

        if (result.getServerReachabilityMetric() != null) {
            put(features, "tcpConnectionTimeMs",
                    result.getServerReachabilityMetric()
                            .getConnectionTime());
        }

        if (result.getServerMetric() != null) {
            put(features, "cpuUsagePercent",
                    result.getServerMetric().getCpuUsage());
            put(features, "memoryUsagePercent",
                    result.getServerMetric().getMemoryUsage());
            put(features, "diskUsagePercent",
                    result.getServerMetric().getDiskUsage());
            put(features, "uptimeSeconds",
                    result.getServerMetric().getUptime());
            put(features, "loadAverage",
                    result.getServerMetric().getLoadAverage());
            put(features, "processCount",
                    result.getServerMetric().getProcessCount());
        }

        return Map.copyOf(features);
    }

    private void put(
            Map<String, Double> features,
            String featureName,
            Number value
    ) {
        if (value != null) {//gelen veri null ise ekleyip anomali motorunu patlatmaz sadece değeri olan metrikleri haritaya ekler.
            features.put(featureName, value.doubleValue());
        }
    }
}
