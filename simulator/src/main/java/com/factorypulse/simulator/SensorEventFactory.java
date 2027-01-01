package com.factorypulse.simulator;

import com.factorypulse.common.EquipmentStatus;
import com.factorypulse.common.SensorEvent;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Component
public class SensorEventFactory {

    private static final String[] PROCESSES = {"PRESS", "WELD", "PAINT", "ASSEMBLY"};

    public SensorEvent create(UUID runId, int index, long seq, boolean stopped, boolean overheated) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        return new SensorEvent(
                UUID.randomUUID(),
                equipmentId(index),
                "LINE-%02d".formatted(index / 100 + 1),
                PROCESSES[index % PROCESSES.length],
                runId,
                seq,
                Instant.now(),
                70 +  random.nextDouble(-2, 2) + (overheated ? 25 : 0),
                0.3 + random.nextDouble(-0.05, 0.05),
                12 + random.nextDouble(-1, 1),
                stopped ? EquipmentStatus.STOPPED : EquipmentStatus.RUNNING);

    }

    static String equipmentId(int index) {
        return "EQ-%04d".formatted(index + 1);
    }
}