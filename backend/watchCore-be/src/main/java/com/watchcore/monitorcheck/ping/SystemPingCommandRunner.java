package com.watchcore.monitorcheck.ping;

import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;

//işletim sistemi özelinde dönülen komutların terminale basılacağı commandRunner metodunun içi doldurulur.
@Component
public class SystemPingCommandRunner implements PingCommandRunner {

    @Override
    public PingCommandResult run(
            List<String> command,
            Duration processTimeout
    ) throws IOException, InterruptedException {
        Process process = new ProcessBuilder(command)
                .redirectErrorStream(true)//terminaldeki standart çıktı ile hata çıktısını birleştiri.
                .start();


        //komut terminale gönderildikten sonra ana java threadini beklemeye alır
        //belirtilen zaman aşımı süresinde komutun bitmesi beklenir ancak bitmezse false döner.
        boolean completed = process.waitFor(
                processTimeout.toMillis(),
                TimeUnit.MILLISECONDS
        );

        //komut yanıt vermediyse işletim sistemindeki süreci bloklar
        if (!completed) {
            process.destroyForcibly();
            process.waitFor();

            return new PingCommandResult(
                    -1,
                    readOutput(process),
                    true
            );
        }

        return new PingCommandResult(
                process.exitValue(),
                readOutput(process),
                false
        );
    }

    private String readOutput(Process process) throws IOException {
        return new String(
                process.getInputStream().readAllBytes(),
                StandardCharsets.UTF_8
        );
    }
}
