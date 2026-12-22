package com.watchcore.monitorcheck.ping;

import com.watchcore.common.exception.BadRequestException;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;

@Component
public class PingCommandFactory {

    private static final int PACKET_COUNT = 4;//terminalde bir ıpye ping atıldığında
    // kaç defa paket gönderilip yanıt bekleneceğini belirten Paket Sayısıdır.

    public List<String> create(
            String resolvedIp,
            int timeoutMillis
    ) {
        String operatingSystem = System.getProperty("os.name", "")
                .toLowerCase(Locale.ROOT);

        if (operatingSystem.contains("mac")
                || operatingSystem.contains("darwin")) {
            //metod geriye bu string listesini döner ve terminale giderek bu kodları çalıştırır.
            return List.of(
                    "ping",
                    "-n",
                    "-c", //count: 4 paket at
                    String.valueOf(PACKET_COUNT),
                    "-W", // timeout: ms cinsinden zaman aşımı
                    String.valueOf(timeoutMillis),
                    resolvedIp
            );
        }

        if (operatingSystem.contains("linux")) {
            int timeoutSeconds = Math.max(
                    1,
                    (int) Math.ceil(timeoutMillis / 1000.0)
            );

            return List.of(
                    "ping",
                    "-n",
                    "-c",
                    String.valueOf(PACKET_COUNT),
                    "-W",//linux zaman aşımını ms değil saniye cinsinden bekler
                    String.valueOf(timeoutSeconds),
                    resolvedIp
            );
        }

        if (operatingSystem.contains("win")) {
            return List.of(
                    "ping",
                    "-n",// paket sayısı için c yerine n komutunu kullanır(number)ge
                    String.valueOf(PACKET_COUNT),
                    "-w",
                    String.valueOf(timeoutMillis),
                    resolvedIp
            );
        }

        throw new BadRequestException(
                "PING kontrolü bu işletim sisteminde desteklenmiyor."
        );
    }
}
