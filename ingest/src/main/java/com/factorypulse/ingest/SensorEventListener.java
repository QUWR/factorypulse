package com.factorypulse.ingest;

import com.factorypulse.common.EventJson;
import com.factorypulse.common.SensorEvent;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class SensorEventListener {

    private final EventJson eventJson;
    private final SensorEventRepository eventRepository;
    private final MeterRegistry registry;

    public SensorEventListener(EventJson eventJson, SensorEventRepository eventRepository, MeterRegistry registry) {
        this.eventJson = eventJson;
        this.eventRepository = eventRepository;
        this.registry = registry;
    }

    @KafkaListener(topics = "sensor-events", groupId = "ingest")
    public void onMessage(String message) {
        SensorEvent event = eventJson.read(message);
        int saved = eventRepository.insert(event);

        registry.counter("fp.ingest.received").increment();
        if(saved == 0) {
            registry.counter("fp.ingest.duplicate").increment();
        }


    }


}
