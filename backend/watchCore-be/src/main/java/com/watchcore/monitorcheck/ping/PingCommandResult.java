package com.watchcore.monitorcheck.ping;
//terminal komutu çalıştıktan sonra terminalden elde edilen ham çıktıyı ve işlem sonucunu saran Java Record nesnesidir.
public record PingCommandResult(
        int exitCode,
        String output,
        boolean timedOut
        //record javada nesneleri değiştirilemez olarak taşımayı sağlar
) {
}
