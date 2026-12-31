package com.factorypulse.detector;

import com.factorypulse.common.AlarmType;
import com.factorypulse.common.EquipmentStatus;
import com.factorypulse.common.SensorEvent;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

class EquipmentState {

    private static final double MAX_TEMPERATURE = 90;
    private static final int ALARM_COUNT = 3;
    private static final Duration COOLDOWN = Duration.ofMinutes(5);

    private final TemperatureWindow window = new TemperatureWindow();
    private Instant lastEventTime = Instant.EPOCH;      // EPOCH = 1970년. "아직 없음" 대신 씀
    private EquipmentStatus lastStatus = EquipmentStatus.RUNNING;
    private int unusualCount = 0;
    private Instant lastTempAlarm = Instant.EPOCH;

    // ① 늦게 왔나?
    boolean isLate(SensorEvent event) {
        return !event.eventTime().isAfter(lastEventTime);
    }

    // 이벤트 하나를 보고 울려야 할 알람들을 돌려준다. 없으면 빈 목록
    List<AlarmType> check(SensorEvent event) {
        lastEventTime = event.eventTime();

        List<AlarmType> alarms = new ArrayList<>();
        if (justStopped(event.status())) {
            alarms.add(AlarmType.EQUIPMENT_STOPPED);
        }
        if (needsTempAlarm(event)) {
            alarms.add(AlarmType.TEMP_ANOMALY);
        }
        return alarms;
    }

    // ② 방금 멈췄나?
    private boolean justStopped(EquipmentStatus status) {
        boolean stop = (lastStatus == EquipmentStatus.RUNNING) && (status == EquipmentStatus.STOPPED);
        lastStatus = status;

        return stop;
    }

    // ③ 온도가 3번 연속 이상한가?
    private boolean needsTempAlarm(SensorEvent event) {
        double temperature = event.temperature();
        boolean unusual = temperature > MAX_TEMPERATURE || window.isUnusual(temperature);

        if (!unusual) {
            unusualCount = 0;
            window.add(temperature);
            return false;
        }

        unusualCount++;

        if (unusualCount < ALARM_COUNT) {
            return false;
        }

        if (event.eventTime().isBefore(lastTempAlarm.plus(COOLDOWN))) {
            return false;
        }

        lastTempAlarm = event.eventTime();
        return true;
    }
}
