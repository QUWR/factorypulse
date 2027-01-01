package com.factorypulse.detector;

import com.factorypulse.common.AlarmType;
import com.factorypulse.common.EquipmentStatus;
import com.factorypulse.common.SensorEvent;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static com.factorypulse.common.EquipmentStatus.RUNNING;
import static com.factorypulse.common.EquipmentStatus.STOPPED;
import static org.assertj.core.api.Assertions.assertThat;

class EquipmentStateTest {

    private final EquipmentState state = new EquipmentState();
    private int seconds = 0;

    // 부를 때마다 10초 뒤의 이벤트를 만든다
    private SensorEvent next(double temperature, EquipmentStatus status) {
        seconds += 10;
        return event(seconds, temperature, status);
    }

    private SensorEvent event(int seconds, double temperature, EquipmentStatus status) {
        return new SensorEvent(UUID.randomUUID(), "EQ-0001", "LINE-01", "PRESS",
                UUID.fromString("22222222-2222-2222-2222-222222222222"), 1L,
                Instant.parse("2026-12-30T05:00:00Z").plusSeconds(seconds),
                temperature, 0.3, 12, status);
    }

    @Test
    void 멈춘_순간에만_정지_알람을_울린다() {
        assertThat(state.check(next(70, RUNNING))).isEmpty();
        assertThat(state.check(next(70, STOPPED))).containsExactly(AlarmType.EQUIPMENT_STOPPED);
        assertThat(state.check(next(70, STOPPED))).isEmpty();
        assertThat(state.check(next(70, RUNNING))).isEmpty();
        assertThat(state.check(next(70, STOPPED))).containsExactly(AlarmType.EQUIPMENT_STOPPED);

    }

    @Test
    void 온도가_세_번_연속_이상하면_한_번만_울린다() {
        assertThat(state.check(next(95, RUNNING))).isEmpty();
        assertThat(state.check(next(95, RUNNING))).isEmpty();
        assertThat(state.check(next(95, RUNNING))).containsExactly(AlarmType.TEMP_ANOMALY);
        assertThat(state.check(next(95, RUNNING))).isEmpty();

    }

    @Test
    void 중간에_정상이_오면_처음부터_다시_센다() {
        assertThat(state.check(next(95, RUNNING))).isEmpty();
        assertThat(state.check(next(95, RUNNING))).isEmpty();
        assertThat(state.check(next(70, RUNNING))).isEmpty();
        assertThat(state.check(next(95, RUNNING))).isEmpty();
        assertThat(state.check(next(95, RUNNING))).isEmpty();
    }

    @Test
    void 지난번보다_옛날_이벤트는_늦은_것이다() {
        state.check(event(20, 70, RUNNING));
        assertThat(state.isLate(event(10, 70, RUNNING))).isTrue();
        assertThat(state.isLate(event(20, 70, RUNNING))).isTrue();    // 같은 시각 = 중복
        assertThat(state.isLate(event(30, 70, RUNNING))).isFalse();
    }
}