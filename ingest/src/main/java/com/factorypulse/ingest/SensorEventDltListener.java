package com.factorypulse.ingest;

import com.factorypulse.common.InvalidEventException;
import io.micrometer.core.instrument.MeterRegistry;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

@Component
public class SensorEventDltListener {

    private final FailedEventRepository failedEventRepository;
    private final MeterRegistry registry;

    public SensorEventDltListener(FailedEventRepository failedEventRepository, MeterRegistry registry) {
        this.failedEventRepository = failedEventRepository;
        this.registry = registry;
    }

    @KafkaListener(topics = "sensor-events-dlt", groupId = "ingest-dlt")
    public void onDeadLetter(ConsumerRecord<String, String> record) {
        String reason = header(record, KafkaHeaders.DLT_EXCEPTION_MESSAGE);
        String cause = header(record, KafkaHeaders.DLT_EXCEPTION_CAUSE_FQCN);

        FailedEventStatus status = InvalidEventException.class.getName().equals(cause)
                ? FailedEventStatus.DISCARDED
                : FailedEventStatus.NEW;

        failedEventRepository.save(record.key(), record.value(), reason, status);

        registry.counter("fp.ingest.dlt").increment();
    }

    private String header(ConsumerRecord<String, String> record, String name) {
        Header header = record.headers().lastHeader(name);
        return header == null ? null : new String(header.value(), StandardCharsets.UTF_8);
    }
}
