package com.factorypulse.simulator;

import com.factorypulse.common.EquipmentStatus;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

class SensorEventFactoryTest {

    private final SensorEventFactory factory = new SensorEventFactory();

    @Test
    void 과열이면_온도가_90도를_넘는다() {
        assertThat(factory.create(UUID.randomUUID(), 0, 1, false, true).temperature()).isGreaterThan(90);
        assertThat(factory.create(UUID.randomUUID(), 0, 1, false, false).temperature()).isLessThan(90);
    }

    @Test
    void 멈추면_STOPPED다() {
        assertThat(factory.create(UUID.randomUUID(), 0, 1, false, true).status()).isEqualTo(EquipmentStatus.RUNNING);
        assertThat(factory.create(UUID.randomUUID(), 0, 1, true, false).status()).isEqualTo(EquipmentStatus.STOPPED);
    }
}
