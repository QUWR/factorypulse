package com.factorypulse.common;

import java.time.Instant;
import java.util.UUID;

public record SensorEvent(UUID eventId,
                          String equipmentId,
                          String lineId,
                          String process,
                          UUID runId,
                          long seq,
                          Instant eventTime,
                          double temperature,
                          double vibration,
                          double currentAmp,
                          EquipmentStatus status) {
}
