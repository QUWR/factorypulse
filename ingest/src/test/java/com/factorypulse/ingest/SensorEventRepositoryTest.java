package com.factorypulse.ingest;

import com.factorypulse.common.EquipmentStatus;
import com.factorypulse.common.SensorEvent;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@JdbcTest                              // DB와 관련된 것만 켬 (Kafka, 웹은 안 켬)
@Testcontainers                        // @Container가 붙은 것을 띄우고 치워 줌
@Import(SensorEventRepository.class)   // 우리 레포지토리를 추가로 등록
class SensorEventRepositoryTest {

    @Container
    @ServiceConnection                 // yml의 DB 주소 대신 이 DB에 연결
    static PostgreSQLContainer postgres = new PostgreSQLContainer(
            DockerImageName.parse("timescale/timescaledb:latest-pg17")
                    .asCompatibleSubstituteFor("postgres"));

    @Autowired
    private SensorEventRepository repository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final SensorEvent event = new SensorEvent(
            UUID.fromString("11111111-1111-1111-1111-111111111111"),
            "EQ-0001", "LINE-01", "PRESS",
            UUID.fromString("22222222-2222-2222-2222-222222222222"),
            1L,
            Instant.parse("2026-12-22T05:40:00Z"),
            71.5, 0.32, 12.4,
            EquipmentStatus.RUNNING);

    @Test
    void 저장한_값이_컬럼에_맞게_들어간다() {
        repository.insert(event);

        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT * FROM sensor_event WHERE event_id = ?", event.eventId());

        assertThat(row.get("equipment_id")).isEqualTo("EQ-0001");
        assertThat(row.get("line_id")).isEqualTo("LINE-01");
        assertThat(row.get("process")).isEqualTo("PRESS");
        assertThat(row.get("run_id")).isEqualTo( UUID.fromString("22222222-2222-2222-2222-222222222222"));
        assertThat(row.get("seq")).isEqualTo(1L);
        assertThat(row.get("temperature")).isEqualTo(71.5);
        assertThat(row.get("vibration")).isEqualTo(0.32);
        assertThat(row.get("current_amp")).isEqualTo(12.4);
        assertThat(row.get("status")).isEqualTo("RUNNING");
        assertThat(((Timestamp) row.get("event_time")).toInstant()).isEqualTo(event.eventTime());
    }

    @Test
    void 같은_이벤트를_두_번_넣으면_한_줄만_남는다() {
        int first = repository.insert(event);
        int second = repository.insert(event);

        Integer count = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM sensor_event", Integer.class);

        assertThat(first).isEqualTo(1);
        assertThat(second).isEqualTo(0);
        assertThat(count).isEqualTo(1);
    }
}