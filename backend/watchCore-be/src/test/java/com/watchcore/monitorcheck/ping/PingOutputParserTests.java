package com.watchcore.monitorcheck.ping;

import com.watchcore.monitorcheck.model.PingMetricsData;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PingOutputParserTests {

    private final PingOutputParser parser = new PingOutputParser();

    @Test
    void parsesMacOsPingOutput() {
        String output = """
                64 bytes from 1.1.1.1: icmp_seq=0 ttl=58 time=12.400 ms
                64 bytes from 1.1.1.1: icmp_seq=1 ttl=58 time=14.600 ms
                64 bytes from 1.1.1.1: icmp_seq=2 ttl=58 time=13.000 ms
                64 bytes from 1.1.1.1: icmp_seq=3 ttl=58 time=15.000 ms

                --- 1.1.1.1 ping statistics ---
                4 packets transmitted, 4 packets received, 0.0% packet loss
                round-trip min/avg/max/stddev = 12.400/13.750/15.000/1.000 ms
                """;

        PingMetricsData metrics = parser.parse(output, "1.1.1.1");

        assertEquals(4, metrics.getPacketsSent());
        assertEquals(4, metrics.getPacketsReceived());
        assertEquals(0.0, metrics.getPacketLossPercent());
        assertEquals(12.4, metrics.getMinRtt());
        assertEquals(13.75, metrics.getAvgRtt());
        assertEquals(15.0, metrics.getMaxRtt());
        assertEquals(1.93, metrics.getJitter());
    }

    @Test
    void parsesLinuxOutputWithPacketLoss() {
        String output = """
                64 bytes from 8.8.8.8: icmp_seq=1 ttl=117 time=20.1 ms
                64 bytes from 8.8.8.8: icmp_seq=3 ttl=117 time=24.9 ms
                64 bytes from 8.8.8.8: icmp_seq=4 ttl=117 time=22.0 ms

                --- 8.8.8.8 ping statistics ---
                4 packets transmitted, 3 received, 25% packet loss, time 3004ms
                rtt min/avg/max/mdev = 20.100/22.333/24.900/1.961 ms
                """;

        PingMetricsData metrics = parser.parse(output, "8.8.8.8");

        assertEquals(4, metrics.getPacketsSent());
        assertEquals(3, metrics.getPacketsReceived());
        assertEquals(25.0, metrics.getPacketLossPercent());
        assertEquals(22.33, metrics.getAvgRtt());
        assertEquals(3.85, metrics.getJitter());
    }

    @Test
    void parsesNoReplyOutputAsFullPacketLoss() {
        String output = """
                --- 203.0.113.10 ping statistics ---
                4 packets transmitted, 0 packets received, 100.0% packet loss
                """;

        PingMetricsData metrics = parser.parse(output, "203.0.113.10");

        assertEquals(100.0, metrics.getPacketLossPercent());
        assertEquals(0, metrics.getPacketsReceived());
        assertNull(metrics.getAvgRtt());
        assertNull(metrics.getJitter());
    }
}
