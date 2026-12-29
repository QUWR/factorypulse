package com.factorypulse.simulator;

import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.concurrent.ThreadLocalRandom;
import java.util.function.DoubleSupplier;

@Component
public class AnomalyGenerator {

    private final SimulatorProperties.Anomalies props;
    private final MeterRegistry registry;
    private final DoubleSupplier dice;      // 0~1 사이의 수를 주는 주사위

    private final int[] stopLeft;           // 설비마다 앞으로 몇 번 더 멈출지
    private final int[] overheatLeft;       // 설비마다 앞으로 몇 번 더 과열일지

    @Autowired
    public AnomalyGenerator(SimulatorProperties props, MeterRegistry registry) {
        this(props, registry, () -> ThreadLocalRandom.current().nextDouble());
    }

    // 테스트에서 주사위를 바꿔 끼우려고 따로 둔 생성자
    AnomalyGenerator(SimulatorProperties props, MeterRegistry registry, DoubleSupplier dice) {
        this.props = props.anomalies();
        this.registry = registry;
        this.dice = dice;
        this.stopLeft = new int[props.equipmentCount()];
        this.overheatLeft = new int[props.equipmentCount()];
    }

    public boolean nextStopped(int index) {
        return next(stopLeft, index, props.stopRate(), props.stopEvents(), "stop");
    }

    public boolean nextOverheated(int index) {
        return next(overheatLeft, index,  props.overheatRate(), props.overheatEvents(), "overheat");
    }

    private boolean next(int[] left, int index, double rate, int events, String type) {
        if(left[index] == 0 && dice.getAsDouble() < rate) {
            left[index] = events;
            registry.counter("fp.sim.anomaly", "type", type).increment();
        }

        if(left[index] == 0) {
            return false;
        }

        left[index]--;
        return true;
    }
}
