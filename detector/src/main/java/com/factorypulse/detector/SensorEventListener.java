package com.factorypulse.detector;

import com.factorypulse.common.Alarm;
import com.factorypulse.common.EventJson;
import com.factorypulse.common.SensorEvent;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class SensorEventListener {

    private final EventJson eventJson;
    private final AnomalyDetector detector;
    private final AlarmPublisher alarmPublisher;

    public SensorEventListener(EventJson eventJson, AnomalyDetector detector, AlarmPublisher alarmPublisher) {
        this.eventJson = eventJson;
        this.detector = detector;
        this.alarmPublisher = alarmPublisher;
    }

    @KafkaListener(topics = "sensor-events", groupId = "detector")
    public void onMessage(String message) {
        SensorEvent event = eventJson.read(message);
        for (Alarm alarm : detector.detect(event)) {
            alarmPublisher.publish(alarm);
        }
    }
}
