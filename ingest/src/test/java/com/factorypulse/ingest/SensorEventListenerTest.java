package com.factorypulse.ingest;

import com.factorypulse.common.EquipmentStatus;
import com.factorypulse.common.EventJson;
import com.factorypulse.common.InvalidEventException;
import com.factorypulse.common.SensorEvent;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.mockito.Mockito.*;

public class SensorEventListenerTest {

    private final EventJson eventJson = new EventJson();
    private final SensorEventRepository repository = mock(SensorEventRepository.class);
    private final MeterRegistry registry = new SimpleMeterRegistry();
    private final SensorEventListener listener = new SensorEventListener(eventJson, repository, registry);
    private final  SensorEvent event = new SensorEvent(
            UUID.fromString("11111111-1111-1111-1111-111111111111"),
            "EQ-0001", "LINE-01", "PRESS",
            UUID.fromString("22222222-2222-2222-2222-222222222222"), 1L,
            Instant.parse("2026-12-22T05:40:00Z"),
            71.5, 0.32, 12.4,
            EquipmentStatus.RUNNING);

    @Test
    void 정상_이벤트는_저장한다() {
        when(repository.insert(event)).thenReturn(1);

        listener.onMessage(eventJson.write(event));

        verify(repository).insert(event);
        assertThat(registry.counter("fp.ingest.received").count()).isEqualTo(1);
        assertThat(registry.counter("fp.ingest.duplicate").count()).isEqualTo(0);
    }

    @Test
    void 깨진_이벤트는_예외를_던지고_저장하지_않는다() {
        assertThatThrownBy(() -> listener.onMessage("{깨진 JSON"))
                     .isInstanceOf(InvalidEventException.class);

        verify(repository, never()).insert(any());

        assertThat(registry.counter("fp.ingest.received").count()).isEqualTo(0);


    }

    @Test
    void 같은_이벤트가_또_오면_중복으로_센다() {
        when(repository.insert(event)).thenReturn(1, 0);  // 첫 번째는 1, 두 번째는 0

        listener.onMessage(eventJson.write(event));
        listener.onMessage(eventJson.write(event));

        assertThat(registry.counter("fp.ingest.received").count()).isEqualTo(2);
        assertThat(registry.counter("fp.ingest.duplicate").count()).isEqualTo(1);
        assertThat(registry.get("fp.ingest.e2e.latency").timer().count()).isEqualTo(1);
    }


}
