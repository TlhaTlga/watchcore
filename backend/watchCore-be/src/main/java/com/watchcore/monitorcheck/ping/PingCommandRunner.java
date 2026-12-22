package com.watchcore.monitorcheck.ping;

import java.io.IOException;
import java.time.Duration;
import java.util.List;

public interface PingCommandRunner {

    //işletim sistemi komutlarının terminalde çalıştırılmasını sağlayacak metod imzasıdır.
    PingCommandResult run(
            List<String> command,
            Duration processTimeout//terminal komutunun en fazla ne kadar çalışacağını belirten zaman aşımı süresidir.
    ) throws IOException, InterruptedException;
}
