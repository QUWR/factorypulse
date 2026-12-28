package com.factorypulse.ingest;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class FailedEventRepository {

    private final JdbcTemplate jdbcTemplate;

    public FailedEventRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void save(String eventKey, String payload, String reason, FailedEventStatus status) {
        jdbcTemplate.update("INSERT INTO failed_event (event_key, payload, reason, status) VALUES (?, ?, ?, ?)",
                eventKey, payload, reason, status.name());

    }

    public List<FailedEvent> findNew() {
        return jdbcTemplate.query(
                "SELECT id, event_key, payload FROM failed_event WHERE status = 'NEW' ORDER BY id",
                (rs, rowNum) -> new FailedEvent(
                        rs.getLong("id"),
                        rs.getString("event_key"),
                        rs.getString("payload")));
    }

    public void markReplayed(long id) {
        jdbcTemplate.update("UPDATE failed_event SET status = 'REPLAYED', replayed_at = now() WHERE id = ?", id);
    }
}
