package com.watchcore.monitorcheck.server;

import java.io.IOException;
import java.net.InetAddress;

public interface TcpConnector {

    long connect(
            InetAddress address,
            int port,
            int timeoutMillis
    ) throws IOException;
}
