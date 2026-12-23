package com.factorypulse.simulator;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "fp.sim.enabled=false",
        "spring.kafka.admin.auto-create=false"   // 토픽 생성도 하지 않음
})
class SimulatorApplicationTests {

    @Test
    void contextLoads() {
    }

}
