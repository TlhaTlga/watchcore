package com.watchcore.fingerprint.service;

import com.watchcore.fingerprint.model.FingerprintAnalysis;
import com.watchcore.monitor.enums.MonitorStatus;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
public class RobustBaselineAnalyzer {

    //anomali kararı verebilmek için dbde en az 10 geçmiş başarılı örnek veri olması gerekir.
    // 10dan azsa sistem henüz öğrenme aşamasındadır.
    static final int MINIMUM_BASELINE_SAMPLES = 10;

    //eşik değer
    static final double ANOMALY_THRESHOLD = 3.5;

    //medyan değerini sapmaya ölçeklemek için kullanılan sabit
    private static final double MODIFIED_Z_SCORE_FACTOR = 0.6745;


    private static final double MAXIMUM_SCORE = 10.0;

    public FingerprintAnalysis analyze(
            Map<String, Double> currentFeatures,//anlık kontrol sonucu elde edilen metrikler
            List<Map<String, Double>> historicalFeatures,//geçmiş başarılı metriklerin listesi
            MonitorStatus currentStatus,//monitörün şu anki durumu
            String errorType//hata tipi
    ) {
        Map<String, Double> medians = new LinkedHashMap<>();//her metriğin geçmiş median değerini saklar
        Map<String, Double> deviationScores = new LinkedHashMap<>();//sapma skoru
        List<String> reasons = new ArrayList<>();//anomali nedenleri
        double anomalyScore = 0;//en yüksek sapma skorunu ölçmek için 0dan başlatılır.
        boolean comparableBaselineFound = false;//en az bir metrik için kıyaslanabilir geçmiş veri bulundu mu flagi

        //anlık metrik değerini alır ayrıca eski metrik değerlerini bir liste olarak toplar
        for (Map.Entry<String, Double> currentFeature
                : currentFeatures.entrySet()) {
            List<Double> values = historicalValues(
                    historicalFeatures,
                    currentFeature.getKey()
            );

            if (values.size() < MINIMUM_BASELINE_SAMPLES) {
                continue;
            }

            comparableBaselineFound = true;
            double median = median(values);
            double mad = medianAbsoluteDeviation(values, median);
            double featureScore = deviationScore(
                    currentFeature.getValue(),
                    median,
                    mad
            );

            //medyan değerini virgülden sonra iki basamağa yuvarlayarak haritalara kaydeder
            medians.put(currentFeature.getKey(), round(median));
            deviationScores.put(
                    currentFeature.getKey(),
                    round(featureScore)
            );
            //eğer metriğin sapma değeri önceki metriklerden yüksekse skor güncellenir.
            anomalyScore = Math.max(anomalyScore, featureScore);

            if (featureScore >= ANOMALY_THRESHOLD) {
                reasons.add(
                        "DEVIATION_"
                        + currentFeature.getKey()
                                .replaceAll(
                                        "(?<=[a-z0-9])(?=[A-Z])",
                                        "_"
                                )
                                .toUpperCase(Locale.ROOT)
                );
            }
        }

        //sistem down ise skor direkt 10.0a çekilir ve sebebine status_down ekler.
        if (currentStatus == MonitorStatus.DOWN) {
            anomalyScore = Math.max(anomalyScore, MAXIMUM_SCORE);
            reasons.add("STATUS_DOWN");
        }
        //degraged ise skor en az 5.0 olur
        else if (currentStatus == MonitorStatus.DEGRADED) {
            anomalyScore = Math.max(anomalyScore, 5.0);
            reasons.add("STATUS_DEGRADED");
        }


        if (errorType != null && !errorType.isBlank()) {
            reasons.add("ERROR_" + errorType);
        }


        boolean baselineReady = comparableBaselineFound
                && historicalFeatures.size()
                >= MINIMUM_BASELINE_SAMPLES;
        boolean anomalous = anomalyScore >= ANOMALY_THRESHOLD
                || currentStatus == MonitorStatus.DOWN
                || currentStatus == MonitorStatus.DEGRADED;

        if (!baselineReady && reasons.isEmpty()) {
            reasons.add("BASELINE_LEARNING");
        }

        //sonuçlar finger print analysis nesnesinde döner
        return new FingerprintAnalysis(
                baselineReady,
                historicalFeatures.size(),
                round(Math.min(anomalyScore, MAXIMUM_SCORE)),
                anomalous,
                Map.copyOf(medians),
                Map.copyOf(deviationScores),
                List.copyOf(reasons)
        );
    }

    //eski kontrol listesinden gerekli metriği çeker ve eğer geçersiz değer varsa siler
    private List<Double> historicalValues(
            List<Map<String, Double>> history,
            String featureName
    ) {
        return history.stream()
                .map(features -> features.get(featureName))
                .filter(value -> value != null
                        && Double.isFinite(value))
                .toList();
    }

    //orijinal liste bozulmasın diye yeni liste oluşturulur
    private double median(List<Double> values) {
        List<Double> sortedValues = new ArrayList<>(values);
        Collections.sort(sortedValues);//sayıları küçükten büyüğe sıralar
        int middle = sortedValues.size() / 2; //ortadaki değeri hesaplar

        if (sortedValues.size() % 2 == 0) {//tek sayıda indis varsa ortadaki ve solundaki değeri toplayıp ikiye bölre
            return (
                    sortedValues.get(middle - 1)
                    + sortedValues.get(middle)
            ) / 2.0;
        }

        return sortedValues.get(middle);
    }

    //eski değerlerin medyandan ne kadar saptığını bulur . tüm sonuçların pozitif olmasını sağlar.
    private double medianAbsoluteDeviation(
            List<Double> values,
            double median
    ) {
        List<Double> deviations = values.stream()
                .map(value -> Math.abs(value - median))
                .toList();
        return median(deviations);//oluşan listenin tekrar medyanını alır.(mad)
    }

    private double deviationScore(
            double currentValue,
            double median,
            double mad
    ) {
        double difference = Math.abs(currentValue - median);//anlık değer ile geçmiş median arasındaki farkı alır

        if (mad > 0.000001) { //sıfıra bölünme koruması sağlar. eğer mad sıfırdan büyükse klasik formül uygulanır
            return MODIFIED_Z_SCORE_FACTOR * difference / mad;
        }

        double fallbackScale = Math.max( //mad sıfır gelirse sistem kendi güvenilir ölçeğini medianın %5ini alır.  değer 1den küçükse 1 kabul eder.
                Math.abs(median) * 0.05,
                1.0
        );
        return difference / fallbackScale;
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
