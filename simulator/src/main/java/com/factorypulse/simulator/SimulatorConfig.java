package com.factorypulse.simulator;

import com.factorypulse.common.EventJson;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class SimulatorConfig {

    public static final String SENSOR_EVENTS = "sensor-events";

    @Bean
    NewTopic sensorEventsTopic() {
        return TopicBuilder.name(SENSOR_EVENTS)
                .partitions(12)
                .replicas(1)
                .build();
    }

    @Bean
    EventJson eventJson() {
        return new EventJson();
    }
}
