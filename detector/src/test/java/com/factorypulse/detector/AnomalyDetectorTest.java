package com.factorypulse.detector;

import com.factorypulse.common.Alarm;
import com.factorypulse.common.AlarmType;
import com.factorypulse.common.EquipmentStatus;
import com.factorypulse.common.SensorEvent;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static com.factorypulse.common.EquipmentStatus.STOPPED;
import static com.factorypulse.common.EquipmentStatus.RUNNING;
import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;

class AnomalyDetectorTest {

    private final MeterRegistry registry = new SimpleMeterRegistry();
    private final AnomalyDetector detector = new AnomalyDetector(registry);

    private SensorEvent event(String equipmentId, int seconds, double temperature, EquipmentStatus status) {
        return new SensorEvent(UUID.randomUUID(), equipmentId, "LINE-01", "PRESS",
                UUID.fromString("22222222-2222-2222-2222-222222222222"),1L,
                Instant.parse("2026-12-30T05:00:00Z").plusSeconds(seconds),
                temperature, 0.3, 12, status);
    }

    @Test
    void 멈추면_알람을_한_건_만든다() {
        SensorEvent stopped = event("EQ-0001", 10, 70, STOPPED);

        List<Alarm> alarms = detector.detect(stopped);

        assertThat(alarms).hasSize(1);

        Alarm alarm = alarms.get(0);
        assertThat(alarm.type()).isEqualTo(AlarmType.EQUIPMENT_STOPPED);
        assertThat(alarm.equipmentId()).isEqualTo(stopped.equipmentId());
        assertThat(alarm.eventTime()).isEqualTo(stopped.eventTime());
    }

    @Test
    void 설비마다_따로_센다() {
        assertThat(detector.detect(event("EQ-0001", 10, 95, RUNNING))).isEmpty();
        assertThat(detector.detect(event("EQ-0001", 20, 95, RUNNING))).isEmpty();
        assertThat(detector.detect(event("EQ-0002", 30, 95, RUNNING))).isEmpty();
    }

    @Test
    void 늦은_이벤트는_세기만_하고_넘어간다() {
        detector.detect(event("EQ-0001", 20, 70, RUNNING));

        assertThat(detector.detect(event("EQ-0001", 10, 70, STOPPED))).isEmpty();
        assertThat(registry.get("fp.detector.late").counter().count()).isEqualTo(1);

    }
}