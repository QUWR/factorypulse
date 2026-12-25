package com.factorypulse.ingest;

import com.factorypulse.common.EventJson;
import com.factorypulse.common.SensorEvent;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class SensorEventListener {

    private final EventJson eventJson;
    private final SensorEventRepository eventRepository;

    public SensorEventListener(EventJson eventJson, SensorEventRepository eventRepository) {
        this.eventJson = eventJson;
        this.eventRepository = eventRepository;
    }

    @KafkaListener(topics = "sensor-events", groupId = "ingest")
    public void onMessage(String message) {
        SensorEvent event = eventJson.read(message);
        eventRepository.insert(event);

    }


}
