package com.watchcore.monitorcheck.server;

import java.net.InetAddress;
import java.net.UnknownHostException;

public interface HostResolver {

    InetAddress[] resolve(String host) throws UnknownHostException;
}
