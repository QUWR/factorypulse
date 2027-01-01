package com.factorypulse.ingest;

import com.factorypulse.common.SensorEvent;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.ZoneOffset;

@Repository
public class SensorEventRepository {

    private static final String INSERT = """
            INSERT INTO sensor_event
              (event_id, equipment_id, line_id, process, run_id, seq, event_time,
               temperature, vibration, current_amp, status)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT (event_id, event_time) DO NOTHING
            """;

    private final JdbcTemplate jdbcTemplate;

    public SensorEventRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public int insert(SensorEvent event) {
        return jdbcTemplate.update(INSERT, event.eventId(), event.equipmentId(), event.lineId(),
                event.process(), event.runId(), event.seq(), event.eventTime().atOffset(ZoneOffset.UTC), event.temperature(), event.vibration(),
                event.currentAmp(), event.status().name());
    }
}
