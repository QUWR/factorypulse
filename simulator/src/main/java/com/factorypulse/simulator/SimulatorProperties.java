package com.factorypulse.simulator;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("fp.sim")
public record SimulatorProperties(int equipmentCount, int intervalSeconds, Faults faults, Anomalies anomalies) {
    public record Faults(double duplicateRate, double delayRate, int delaySeconds) {
    }
    public record Anomalies(double stopRate, int stopEvents, double overheatRate, int overheatEvents) {

    }

}
