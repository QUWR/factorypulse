package com.factorypulse.common;

import java.time.Instant;
import java.util.UUID;

public record Alarm(UUID alarmId,
                    String equipmentId, String lineId, String process,
                    AlarmType type,
                    Instant eventTime,
                    double value) {
}
