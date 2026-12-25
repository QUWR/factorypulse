package com.factorypulse.ingest;

import com.factorypulse.common.EquipmentStatus;
import com.factorypulse.common.EventJson;
import com.factorypulse.common.InvalidEventException;
import com.factorypulse.common.SensorEvent;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.mockito.Mockito.*;

public class SensorEventListenerTest {

    private final EventJson eventJson = new EventJson();
    private final SensorEventRepository repository = mock(SensorEventRepository.class);
    private final SensorEventListener listener = new SensorEventListener(eventJson, repository);

    @Test
    void 정상_이벤트는_저장한다() {
        SensorEvent event = new SensorEvent(
                UUID.fromString("11111111-1111-1111-1111-111111111111"),
                "EQ-0001", "LINE-01", "PRESS",
                1L,
                Instant.parse("2026-12-22T05:40:00Z"),
                71.5, 0.32, 12.4,
                EquipmentStatus.RUNNING);

        String write = eventJson.write(event);
        listener.onMessage(write);

        verify(repository).insert(event);
    }

    @Test
    void 깨진_이벤트는_예외를_던지고_저장하지_않는다() {
        assertThatThrownBy(() -> listener.onMessage("{깨진 JSON"))
                     .isInstanceOf(InvalidEventException.class);

        verify(repository, never()).insert(any());
    }
}
