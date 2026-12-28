package com.factorypulse.ingest;

import com.factorypulse.common.EventJson;
import com.factorypulse.common.InvalidEventException;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class IngestConfig {

    @Bean
    EventJson eventJson() {
        return new EventJson();
    }

    @Bean
    NewTopic sensorEventsDltTopic() {
        return TopicBuilder.name("sensor-events-dlt")
                .partitions(12)
                .replicas(1)
                .build();
    }

    @Bean
    DefaultErrorHandler errorHandler(KafkaTemplate<?, ?> kafkaTemplate) {
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(kafkaTemplate);

        DefaultErrorHandler handler = new DefaultErrorHandler(recoverer, new FixedBackOff(500, 3));
        handler.addNotRetryableExceptions(InvalidEventException.class);

        return handler;

    }
}
