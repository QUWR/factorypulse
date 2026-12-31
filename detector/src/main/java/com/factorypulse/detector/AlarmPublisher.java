package com.factorypulse.detector;

import com.factorypulse.common.Alarm;
import com.factorypulse.common.EventJson;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class AlarmPublisher {

    private static final Logger log = LoggerFactory.getLogger(AlarmPublisher.class);

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final EventJson eventJson;
    private final MeterRegistry registry;

    public AlarmPublisher(KafkaTemplate<String, String> kafkaTemplate, EventJson eventJson, MeterRegistry registry) {
        this.kafkaTemplate = kafkaTemplate;
        this.eventJson = eventJson;
        this.registry = registry;
    }

    public void publish(Alarm alarm) {
        kafkaTemplate.send("alarms", alarm.equipmentId(), eventJson.write(alarm))
                .whenComplete((result, ex) -> count(alarm, ex));
    }

    private void count(Alarm alarm, Throwable ex) {
        registry.counter("fp.detector.alarm",
                "type", alarm.type().name(),
                "result", ex == null ? "ok" : "fail").increment();
        if (ex != null) {
            log.error("알람 전송 실패: {}", alarm, ex);
        }
    }
}
