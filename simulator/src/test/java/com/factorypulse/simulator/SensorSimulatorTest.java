package com.factorypulse.simulator;

import com.factorypulse.common.EventJson;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.kafka.KafkaException;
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

    private final MeterRegistry registry = new SimpleMeterRegistry();

    // 설비 20대, 10초 주기 → 한 번에 2대씩
    private final SensorSimulator simulator = new SensorSimulator(
            kafka, new EventJson(), new SensorEventFactory(),
            new SimulatorProperties(20, 10), registry);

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

    @Test
    void 한_건이_바로_실패해도_실패로_세고_나머지를_보낸다() {
        when(kafka.send(anyString(), eq("EQ-0001"), anyString()))
                .thenThrow(new KafkaException("Send failed", new RuntimeException("Kafka 연결 안 됨")));

        simulator.tick();   // EQ-0001, EQ-0011을 보내는 차례

        verify(kafka).send(eq("sensor-events"), eq("EQ-0011"), anyString());
        assertThat(registry.counter("fp.sim.sent", "result", "fail").count()).isEqualTo(1);
    }
}