package com.factorypulse.simulator;

import com.factorypulse.common.EventJson;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.kafka.KafkaException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.TaskScheduler;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class SensorSimulatorTest {

    @SuppressWarnings("unchecked")
    private final KafkaTemplate<String, String> kafka = mock(KafkaTemplate.class);
    private final MeterRegistry registry = new SimpleMeterRegistry();
    private final TaskScheduler scheduler = mock(TaskScheduler.class);

    // 설비 20대, 10초 주기 → 한 번에 2대씩
    private final SensorSimulator simulator = simulatorWith(0, 0);

    private SensorSimulator simulatorWith(double duplicateRate, double delayRate) {
        SimulatorProperties props = new SimulatorProperties(20, 10,
                new SimulatorProperties.Faults(duplicateRate, delayRate, 30),
                new SimulatorProperties.Anomalies(0, 30, 0, 6));

        return new SensorSimulator(kafka, new EventJson(), new SensorEventFactory(),
                props, registry, scheduler, new AnomalyGenerator(props, registry));
    }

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

    @Test
    void 중복_모드면_똑같은_이벤트를_두_번_보낸다() {
        simulatorWith(1, 0).tick();

        ArgumentCaptor<String> values = ArgumentCaptor.forClass(String.class);
        verify(kafka, times(4))
                .send(eq("sensor-events"), anyString(), values.capture());

        // Set은 같은 값을 하나만 담아요
        assertThat(new HashSet<>(values.getAllValues())).hasSize(2);
    }

    @Test
    void 지연_모드면_바로_보내지_않고_예약한_뒤에_보낸다() {
        simulatorWith(0, 1).tick();

        verify(kafka, never()).send(anyString(), anyString(), anyString());

        ArgumentCaptor<Runnable> tasks = ArgumentCaptor.forClass(Runnable.class);
        verify(scheduler, times(2)).schedule(tasks.capture(), any(Instant.class));

        tasks.getAllValues().forEach(Runnable::run);

        verify(kafka, times(2)).send(anyString(), anyString(), anyString());
    }

    @Test
    void 켜져_있는_동안은_runId가_같고_다시_켜면_달라진다() {
        simulator.tick();             // 2대
        simulator.tick();             // 2대 더
        simulatorWith(0, 0).tick();   // 다시 켠 시뮬레이터, 2대

        ArgumentCaptor<String> values = ArgumentCaptor.forClass(String.class);
        verify(kafka, times(6)).send(anyString(), anyString(), values.capture());

        List<UUID> runIds = values.getAllValues().stream()
                .map(text -> new EventJson().read(text).runId())
                .toList();

        assertThat(runIds.subList(0, 4)).containsOnly(runIds.get(0));

        assertThat(runIds.get(0)).isNotEqualTo(runIds.get(4));
    }

    @Test
    void 설비마다_마지막_번호를_알려준다() {
        for (int i = 0; i < 11; i++) {   // 설비 20대, 10초 주기
            simulator.tick();
        }

        SensorSimulator.LastSeq result = simulator.lastSeq();

        assertThat(result.lastSeqs())
                .hasSize(20)
                .containsEntry("EQ-0001", 2L)
                .containsEntry("EQ-0002", 1L);
    }

}