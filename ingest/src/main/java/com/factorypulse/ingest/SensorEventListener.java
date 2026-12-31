package com.factorypulse.ingest;

import com.factorypulse.common.EventJson;
import com.factorypulse.common.SensorEvent;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

@Component
public class SensorEventListener {

    private final EventJson eventJson;
    private final SensorEventRepository eventRepository;
    private final MeterRegistry registry;
    private final Timer latency;

    public SensorEventListener(EventJson eventJson, SensorEventRepository eventRepository, MeterRegistry registry) {
        this.eventJson = eventJson;
        this.eventRepository = eventRepository;
        this.registry = registry;
        this.latency = Timer.builder("fp.ingest.e2e.latency")
                .publishPercentileHistogram()          // p99를 구할 수 있게 구간별로 세어 둠
                .register(registry);
    }

    @KafkaListener(topics = "sensor-events", groupId = "ingest")
    public void onMessage(String message) {
        SensorEvent event = eventJson.read(message);
        int saved = eventRepository.insert(event);

        registry.counter("fp.ingest.received").increment();
        if(saved == 0) {
            registry.counter("fp.ingest.duplicate").increment();
        } else {
            latency.record(Duration.between(event.eventTime(), Instant.now()));
        }


    }


}
