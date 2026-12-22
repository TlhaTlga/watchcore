package com.watchcore;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "watchcore.monitor.scheduler.enabled=false")
class WatchCoreBeApplicationTests {

    @Test
    void contextLoads() {
    }

}
