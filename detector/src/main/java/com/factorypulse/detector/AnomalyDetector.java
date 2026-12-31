package com.factorypulse.detector;

import com.factorypulse.common.Alarm;
import com.factorypulse.common.AlarmType;
import com.factorypulse.common.SensorEvent;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class AnomalyDetector {

    private final Map<String, EquipmentState> states = new ConcurrentHashMap<>();   // 설비 번호 → 감시원
    private final MeterRegistry registry;

    public AnomalyDetector(MeterRegistry registry) {
        this.registry = registry;
    }

    public List<Alarm> detect(SensorEvent event) {
        // 담당 감시원을 찾고, 없으면 새로 붙인다
        EquipmentState state = states.computeIfAbsent(event.equipmentId(), id -> new EquipmentState());

        if(state.isLate(event)){
            registry.counter("fp.detector.late").increment();
            return (List.of());
        }

        List<Alarm> alarms = new ArrayList<>();
        for (AlarmType type : state.check(event)) {     // 맨 처음에 딱 한 번만 부름
            alarms.add(toAlarm(type, event));
        }
        return alarms;
    }

    private Alarm toAlarm(AlarmType type, SensorEvent event) {
        UUID alarmId = UUID.nameUUIDFromBytes(
                (event.eventId() + type.name()).getBytes(StandardCharsets.UTF_8));

        return new Alarm(alarmId, event.equipmentId(), event.lineId(), event.process(), type, event.eventTime(), event.temperature());
    }
}