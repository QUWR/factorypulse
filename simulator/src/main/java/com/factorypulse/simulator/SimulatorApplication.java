package com.factorypulse.simulator;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling              // @Scheduled를 켜는 스위치. 빠지면 에러 없이 아무 일도 안 일어남
@ConfigurationPropertiesScan   // SimulatorProperties를 찾아 등록
@SpringBootApplication
public class SimulatorApplication {

    public static void main(String[] args) {
        SpringApplication.run(SimulatorApplication.class, args);
    }

}
