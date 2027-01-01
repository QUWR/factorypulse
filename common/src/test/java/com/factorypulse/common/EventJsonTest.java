package com.factorypulse.common;

import org.junit.jupiter.api.Test;
import tools.jackson.core.JacksonException;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class EventJsonTest {

    private final EventJson json = new EventJson();
    private final SensorEvent event = new SensorEvent(
            UUID.fromString("11111111-1111-1111-1111-111111111111"),
            "EQ-0001", "LINE-01", "PRESS",
            UUID.fromString("22222222-2222-2222-2222-222222222222"),
            1L,
            Instant.parse("2026-12-22T05:40:00Z"),
            71.5, 0.32, 12.4,
            EquipmentStatus.RUNNING);

    @Test
    void 변환했다가_되돌리면_같은_이벤트다() {
        String text = json.write(event);
        SensorEvent restored = json.read(text);

        assertThat(restored).isEqualTo(event);
    }

    @Test
    void 시각은_ISO_문자열로_저장된다() {
        String text = json.write(event);

        assertThat(text).contains("\"2026-12-22T05:40:00Z\"");
    }

    @Test
    void 깨진_JSON이면_InvalidEventException이_난다() {
        assertThatThrownBy(() -> json.read("{깨진 json"))
                .isInstanceOf(InvalidEventException.class)
                .hasCauseInstanceOf(JacksonException.class);
    }

    @Test
    void 필수_값이_빠지면_InvalidEventException이_난다() {
        String text = json.write(event).replace("\"equipmentId\":\"EQ-0001\",", "");

        assertThatThrownBy(() -> json.read(text))
                .isInstanceOf(InvalidEventException.class)
                .hasMessageContaining("equipmentId");
    }

    @Test
    void 필수_값이_null이면_InvalidEventException이_난다() {
        String text = json.write(event).replace("\"EQ-0001\"", "null");

        assertThatThrownBy(() -> json.read(text))
                .isInstanceOf(InvalidEventException.class)
                .hasMessageContaining("equipmentId");
    }

    @Test
    void 숫자가_빠지거나_null이면_InvalidEventException이_난다() {
        String missing = json.write(event).replace("\"seq\":1,", "");
        String nullValue = json.write(event).replace("\"temperature\":71.5", "\"temperature\":null");

        assertThatThrownBy(() -> json.read(missing))
                .isInstanceOf(InvalidEventException.class)
                .hasMessageContaining("seq");
        assertThatThrownBy(() -> json.read(nullValue))
                .isInstanceOf(InvalidEventException.class)
                .hasMessageContaining("temperature");
    }

    @Test
    void runId가_없는_옛날_이벤트면_InvalidEventException이_난다() {
        String old = json.write(event)
                .replace("\"runId\":\"22222222-2222-2222-2222-222222222222\",", "");

        assertThatThrownBy(() -> json.read(old))
                .isInstanceOf(InvalidEventException.class)
                .hasMessageContaining("runId");
    }
}
