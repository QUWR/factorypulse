package com.factorypulse.ingest;

import com.factorypulse.common.InvalidEventException;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.CannotGetJdbcConnectionException;
import org.springframework.kafka.support.KafkaHeaders;

import java.nio.charset.StandardCharsets;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class SensorEventDltListenerTest {

    private final FailedEventRepository repository = mock(FailedEventRepository.class);
    private final SensorEventDltListener listener =
            new SensorEventDltListener(repository, new SimpleMeterRegistry());

    @Test
    void 잘못된_이벤트는_DISCARDED로_저장한다() {
        listener.onDeadLetter(recordWithCause(InvalidEventException.class.getName()));

        verify(repository).save("EQ-0001", "{}", null, FailedEventStatus.DISCARDED);
    }

    @Test
    void 그_밖의_오류는_NEW로_저장한다() {
        listener.onDeadLetter(recordWithCause(CannotGetJdbcConnectionException.class.getName()));
        verify(repository).save("EQ-0001", "{}", null, FailedEventStatus.NEW);
    }

    private ConsumerRecord<String, String> recordWithCause(String cause) {
        ConsumerRecord<String, String> record =
                new ConsumerRecord<>("sensor-events-dlt", 0, 0L, "EQ-0001", "{}");
        record.headers().add(KafkaHeaders.DLT_EXCEPTION_CAUSE_FQCN, cause.getBytes(StandardCharsets.UTF_8));
        return record;
    }
}