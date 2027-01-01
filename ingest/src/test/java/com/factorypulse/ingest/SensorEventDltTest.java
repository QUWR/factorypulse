package com.factorypulse.ingest;

import com.factorypulse.common.EquipmentStatus;
import com.factorypulse.common.EventJson;
import com.factorypulse.common.SensorEvent;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@SpringBootTest
@Testcontainers
class SensorEventDltTest {

    @Container
    @ServiceConnection
    static KafkaContainer kafka = new KafkaContainer("apache/kafka:4.4.0");

    @Container
    @ServiceConnection          // 앱이 켜질 때 Flyway가 써요
    static PostgreSQLContainer postgres = new PostgreSQLContainer(
            DockerImageName.parse("timescale/timescaledb:latest-pg17")
                    .asCompatibleSubstituteFor("postgres"));

    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;

    @MockitoBean                // 진짜 대신 가짜 레포지토리를 끼움
    private SensorEventRepository repository;

    @MockitoSpyBean             // 진짜로 동작하면서, 몇 번 불렸는지도 세어 줌
    private EventJson eventJson;

    private final SensorEvent event = new SensorEvent(
            UUID.fromString("11111111-1111-1111-1111-111111111111"),
            "EQ-0001", "LINE-01", "PRESS",
            UUID.fromString("22222222-2222-2222-2222-222222222222"),
            1L,
            Instant.parse("2026-12-22T05:40:00Z"),
            71.5, 0.32, 12.4,
            EquipmentStatus.RUNNING);

    @Test
    void 깨진_이벤트는_저장을_시도하지_않고_DLT로_간다() {
        String text = "{broken json";
        send(text);

        assertThat(readDlt()).isEqualTo(text);
        verify(repository, never()).insert(any());

        verify(eventJson, times(1)).read(text);   // 재시도 없이 한 번만
    }

    @Test
    void DB_오류는_네_번_시도한_뒤_DLT로_간다() {
        when(repository.insert(any()))
                .thenThrow(new DataAccessResourceFailureException("DB 꺼짐"));
        String text = new EventJson().write(event);
        send(text);

        assertThat(readDlt()).isEqualTo(text);
        verify(repository, times(4)).insert(any());
    }

    private void send(String text) {
        kafkaTemplate.send("sensor-events", 0, null, text);   // 0번 칸으로 보냄
    }

    private Object readDlt() {   // DLT 0번 칸에서 한 건 꺼내고 책갈피를 옮김
        ConsumerRecord<?, ?> record = KafkaTestUtils.getOneRecord(
                kafka.getBootstrapServers(), "dlt-test", "sensor-events-dlt",
                0, false, true, Duration.ofSeconds(30));
        assertThat(record).as("30초 안에 DLT로 와야 한다").isNotNull();
        return record.value();
    }
}