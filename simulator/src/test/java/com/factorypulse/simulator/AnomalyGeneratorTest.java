package com.factorypulse.simulator;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.util.function.DoubleSupplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AnomalyGeneratorTest {

    private final DoubleSupplier dice = mock(DoubleSupplier.class);   // 가짜 주사위
    private final MeterRegistry registry = new SimpleMeterRegistry();
    private final AnomalyGenerator anomalies = new AnomalyGenerator(
            new SimulatorProperties(2, 10,
                    new SimulatorProperties.Faults(0, 0, 30),
                    new SimulatorProperties.Anomalies(0.5, 3, 0.5, 2)),
            registry, dice);

    @Test
    void 한번_멈추면_정해진_횟수만큼_이어지고_다시_돈다() {
        when(dice.getAsDouble()).thenReturn(0.0, 0.99);   // 첫 번째는 당첨, 그다음은 꽝

        assertThat(anomalies.nextStopped(0)).isTrue();    // 1번째
        assertThat(anomalies.nextStopped(0)).isTrue();
        assertThat(anomalies.nextStopped(0)).isTrue();
        assertThat(anomalies.nextStopped(0)).isFalse();
        assertThat(registry.counter("fp.sim.anomaly", "type", "stop").count()).isEqualTo(1);
    }

    @Test
    void 설비마다_따로_센다() {
        when(dice.getAsDouble()).thenReturn(0.0, 0.99);

        assertThat(anomalies.nextStopped(0)).isTrue();    // 0번 설비: 당첨
        assertThat(anomalies.nextStopped(1)).isFalse();
        assertThat(anomalies.nextStopped(0)).isTrue();
    }
}