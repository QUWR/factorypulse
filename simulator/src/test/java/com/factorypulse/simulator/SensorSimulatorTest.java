package com.factorypulse.simulator;

import com.factorypulse.common.EventJson;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SensorSimulatorTest {

    @SuppressWarnings("unchecked")
    private final KafkaTemplate<String, String> kafka = mock(KafkaTemplate.class);

    // 설비 20대, 10초 주기 → 한 번에 2대씩
    private final SensorSimulator simulator = new SensorSimulator(
            kafka, new EventJson(), new SensorEventFactory(),
            new SimulatorProperties(20, 10), new SimpleMeterRegistry());

    @BeforeEach
    void setUp() {
        when(kafka.send(anyString(), anyString(), anyString()))
                .thenReturn(CompletableFuture.completedFuture(null));
    }

    @Test
    void 한_주기가_지나면_모든_설비가_한_번씩_보낸다() {
        for (int i = 0; i < 10; i++) {
            simulator.tick();
        }

        ArgumentCaptor<String> keys = ArgumentCaptor.forClass(String.class);
        verify(kafka, times(20)).send(eq("sensor-events"), keys.capture(), anyString());
        assertThat(keys.getAllValues()).doesNotHaveDuplicates();
    }
}