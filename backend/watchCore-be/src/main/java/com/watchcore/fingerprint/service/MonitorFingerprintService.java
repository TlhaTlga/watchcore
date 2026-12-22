package com.watchcore.fingerprint.service;

import com.watchcore.fingerprint.entity.MonitorFingerprint;
import com.watchcore.fingerprint.model.FingerprintAnalysis;
import com.watchcore.fingerprint.repository.MonitorFingerprintRepository;
import com.watchcore.monitor.enums.MonitorStatus;
import com.watchcore.monitorresult.entity.MonitorResult;
import com.watchcore.monitorresult.repository.MonitorResultRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
@RequiredArgsConstructor
public class MonitorFingerprintService {

    private final MonitorResultRepository monitorResultRepository;

    private final MonitorFingerprintRepository fingerprintRepository;

    private final MonitorFeatureExtractor featureExtractor;

    private final RobustBaselineAnalyzer baselineAnalyzer;

    public MonitorFingerprint analyze(MonitorResult currentResult) {
        Map<String, Double> currentFeatures =
                featureExtractor.extract(currentResult);
        List<MonitorResult> historicalResults =
                monitorResultRepository
                        .findTop30ByMonitorIdAndIdNotAndStatusOrderByCheckedAtDesc(
                                currentResult.getMonitor().getId(),
                                currentResult.getId(),
                                MonitorStatus.UP
                        );
        //geçmiş başarılı öznitelikler döner
        List<Map<String, Double>> historicalFeatures =
                historicalResults.stream()
                        .map(featureExtractor::extract)
                        .toList();
        FingerprintAnalysis analysis = baselineAnalyzer.analyze(
                currentFeatures,
                historicalFeatures,
                currentResult.getStatus(),
                currentResult.getErrorType()
        );
        MonitorFingerprint fingerprint = MonitorFingerprint.builder()
                .monitorResult(currentResult)
                .fingerprintHash(createHash(
                        currentResult,
                        currentFeatures
                ))
                .baselineReady(analysis.baselineReady())
                .baselineSampleSize(analysis.baselineSampleSize())
                .anomalyScore(analysis.anomalyScore())
                .anomalous(analysis.anomalous())
                .features(currentFeatures)
                .baselineMedians(analysis.baselineMedians())
                .deviationScores(analysis.deviationScores())
                .reasons(analysis.reasons())
                .build();
        MonitorFingerprint savedFingerprint =
                fingerprintRepository.save(fingerprint);
        currentResult.setFingerprint(savedFingerprint);
        return savedFingerprint;
    }


    //veri sıraları değişirse sha-256 sonuçları farklı çıkacağından tree map kullanılarak sıralamalar garantiye alınmıştır.
    private String createHash(
            MonitorResult result,
            Map<String, Double> features
    ) {
        StringBuilder canonicalValue = new StringBuilder()
                .append(result.getMonitor().getMonitorType())
                .append('|')
                .append(result.getStatus())
                .append('|')
                .append(result.getErrorType() == null
                        ? ""
                        : result.getErrorType());

        new TreeMap<>(features).forEach((key, value) ->
                canonicalValue
                        .append('|')
                        .append(key)
                        .append('=')
                        .append(round(value))
        );

        try {
            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(
                    digest.digest(
                            canonicalValue.toString()
                                    .getBytes(StandardCharsets.UTF_8)
                    )
            );
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "SHA-256 algoritması kullanılamıyor.",
                    exception
            );
        }
    }

    //sayısal minimal farklardan ötürü aşırı hassasiyetle hash değişmesin diye yuvarlama yapar.
    private double round(double value) {
        return Math.round(value * 10000.0) / 10000.0;
    }
}
