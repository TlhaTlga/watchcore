package com.watchcore.monitorcheck.ping;

import com.watchcore.monitorcheck.model.PingMetricsData;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class PingOutputParser {

    //linux ve macos terminal çıktısındaki gönderilen ve alınan paket sayılarını tutar.
    //Pattern.compile ile metin arama işlemlerinin performansını artırmak için regex kalıplarını önden derler.
    private static final Pattern PACKET_SUMMARY = Pattern.compile(
            "(\\d+)\\s+packets transmitted,\\s+(\\d+)(?:\\s+packets)?\\s+received",
            Pattern.CASE_INSENSITIVE
    );

    //windows cmd çıktısındaki paket sayılarını yakalar.
    private static final Pattern WINDOWS_PACKET_SUMMARY = Pattern.compile(
            "Sent\\s*=\\s*(\\d+),\\s*Received\\s*=\\s*(\\d+)",
            Pattern.CASE_INSENSITIVE
    );

    //Her paketin dönüş süresini ms cinsinden yakalar.
    private static final Pattern REPLY_TIME = Pattern.compile(
            "time[=<]\\s*([\\d.,]+)\\s*ms",
            Pattern.CASE_INSENSITIVE
    );


    public PingMetricsData parse(
            String output,
            String resolvedIp
    ) {
        //null metinlerin kodu patlatmasını engeller
        String safeOutput = output == null ? "" : output;
        //Gönderilen ve alınan paket sayılarını bulur
        PacketCounts packetCounts = parsePacketCounts(safeOutput);
        //her paketin gecikme süresini çıkartır.
        List<Double> replyTimes = parseReplyTimes(safeOutput);

        //paket kaybı hesabı
        double packetLossPercent = packetCounts.sent() == 0
                ? 100.0
                : ((packetCounts.sent() - packetCounts.received()) * 100.0)
                / packetCounts.sent();

        return PingMetricsData.builder()
                .resolvedIp(resolvedIp)
                .packetsSent(packetCounts.sent())
                .packetsReceived(packetCounts.received())
                .packetLossPercent(round(packetLossPercent))
                .minRtt(replyTimes.stream().min(Double::compareTo)
                        .map(this::round)
                        .orElse(null))
                .avgRtt(replyTimes.isEmpty()
                        ? null
                        : round(replyTimes.stream()
                                .mapToDouble(Double::doubleValue)
                                .average()
                                .orElse(0)))
                .maxRtt(replyTimes.stream().max(Double::compareTo)
                        .map(this::round)
                        .orElse(null))
                .jitter(calculateJitter(replyTimes))
                .build();
    }

    //önce unix, linux ve mac formatları denenir.
    private PacketCounts parsePacketCounts(String output) {
        Matcher unixMatcher = PACKET_SUMMARY.matcher(output);

        if (unixMatcher.find()) {
            return new PacketCounts(
                    Integer.parseInt(unixMatcher.group(1)),//gönderilen paket sayısı
                    Integer.parseInt(unixMatcher.group(2))//alınan paket sayısı
            );
        }

        //Eğer bulunamazsa windows formatını dener.
        Matcher windowsMatcher = WINDOWS_PACKET_SUMMARY.matcher(output);

        if (windowsMatcher.find()) {
            return new PacketCounts(
                    Integer.parseInt(windowsMatcher.group(1)),
                    Integer.parseInt(windowsMatcher.group(2))
            );
        }

        throw new IllegalArgumentException(
                "PING çıktısında paket özeti bulunamadı."
        );
    }

    private List<Double> parseReplyTimes(String output) {
        Matcher matcher = REPLY_TIME.matcher(output);
        List<Double> replyTimes = new ArrayList<>();

        while (matcher.find()) {// metinde geçen tüm "time = ... ms" kalıplarını tek tek yakalar.
            String normalizedValue = matcher.group(1)
                    .replace(',', '.')//virgüllü sayıları double olarak değiştirir ve listeye ekler
                    .toLowerCase(Locale.ROOT);
            replyTimes.add(Double.parseDouble(normalizedValue));
        }

        return replyTimes;
    }

    //ağ dalgalanmalarını hesap eder
    private Double calculateJitter(List<Double> replyTimes) {
        if (replyTimes.size() < 2) {
            return null;
        }

        double totalDifference = 0;

        for (int index = 1; index < replyTimes.size(); index++) {
            totalDifference += Math.abs(
                    replyTimes.get(index) - replyTimes.get(index - 1)
            );
        }

        return round(totalDifference / (replyTimes.size() - 1));
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private record PacketCounts(int sent, int received) {
    }
}
