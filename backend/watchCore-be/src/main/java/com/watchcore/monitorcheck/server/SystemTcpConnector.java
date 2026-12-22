package com.watchcore.monitorcheck.server;

import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.time.Duration;

@Component
public class SystemTcpConnector implements TcpConnector {

    @Override
    public long connect(
            InetAddress address,
            int port,
            int timeoutMillis
    ) throws IOException {
        long startTime = System.nanoTime();

        try (Socket socket = new Socket()) {
            socket.connect(
                    new InetSocketAddress(address, port),
                    timeoutMillis
            );
        }

        return Duration.ofNanos(
                System.nanoTime() - startTime
        ).toMillis();
    }
}
