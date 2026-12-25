package com.factorypulse.ingest;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "spring.kafka.listener.auto-startup=false")
class IngestApplicationTests {

    @Test
    void contextLoads() {
    }

}
