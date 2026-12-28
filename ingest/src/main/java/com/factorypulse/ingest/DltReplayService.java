package com.factorypulse.ingest;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DltReplayService {

    private final FailedEventRepository failedEventRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;

    public DltReplayService(FailedEventRepository failedEventRepository, KafkaTemplate<String, String> kafkaTemplate) {
        this.failedEventRepository = failedEventRepository;
        this.kafkaTemplate = kafkaTemplate;
    }

    public int replay() {
        List<FailedEvent> events = failedEventRepository.findNew();

        for (FailedEvent event : events) {
            kafkaTemplate.send("sensor-events", event.eventKey(), event.payload()).join();
            failedEventRepository.markReplayed(event.id());
        }

        return events.size();
    }
}
