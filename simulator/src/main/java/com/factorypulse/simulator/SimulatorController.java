package com.factorypulse.simulator;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@ConditionalOnProperty(name = "fp.sim.enabled", havingValue = "true", matchIfMissing = true)
public class SimulatorController {

    private final SensorSimulator simulator;

    public SimulatorController(SensorSimulator simulator) {
        this.simulator = simulator;
    }

    @GetMapping("/sim/last-seq")
    public SensorSimulator.LastSeq lastSeq() {
        return simulator.lastSeq();
    }
}