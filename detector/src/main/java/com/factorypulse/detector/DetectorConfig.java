package com.factorypulse.detector;

import com.factorypulse.common.EventJson;
import com.factorypulse.common.InvalidEventException;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class DetectorConfig {

    @Bean
    public EventJson eventJson() {
        return new EventJson();
    }

    @Bean
    NewTopic alarmsTopic() {
        return TopicBuilder.name("alarms")
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    DefaultErrorHandler errorHandler() {
        // 깨진 이벤트는 로그만 남기고 넘어감. DLT 보관은 ingest가 이미 하고 있음
        DefaultErrorHandler handler = new DefaultErrorHandler(new FixedBackOff(500, 3));
        handler.addNotRetryableExceptions(InvalidEventException.class);
        return handler;
    }
}
