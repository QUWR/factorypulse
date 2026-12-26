package com.factorypulse.simulator;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("fp.sim")
public record SimulatorProperties(int equipmentCount, int intervalSeconds, Faults faults) {
    public record Faults(double duplicateRate, double delayRate, int delaySeconds) {
    }
}
