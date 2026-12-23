package com.factorypulse.simulator;

import com.factorypulse.common.EventJson;
import com.factorypulse.common.SensorEvent;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.KafkaException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "fp.sim.enabled", havingValue = "true", matchIfMissing = true)
public class SensorSimulator {

    private static final Logger log = LoggerFactory.getLogger(SensorSimulator.class);

    private final KafkaTemplate<String, String> kafka;
    private final EventJson json;
    private final SensorEventFactory factory;
    private final SimulatorProperties props;
    private final MeterRegistry registry;

    private final long[] seqs;  // 설비마다 따로 세는 번호
    private long tickCount = 0;

    public SensorSimulator(KafkaTemplate<String, String> kafka, EventJson json,
                           SensorEventFactory factory, SimulatorProperties props,
                           MeterRegistry registry) {
        this.kafka = kafka;
        this.json = json;
        this.factory = factory;
        this.props = props;
        this.registry = registry;
        this.seqs = new long[props.equipmentCount()];
    }

    @Scheduled(fixedRate = 1000)
    void tick() {
        int groupNum = (int) (tickCount % props.intervalSeconds());
        tickCount++;
        for (int i = groupNum; i < props.equipmentCount(); i += props.intervalSeconds()) {
            seqs[i]++;
            SensorEvent event = factory.create(i, seqs[i]);
            send(event);
        }
    }

    private void send(SensorEvent event) {
        try {
            kafka.send(SimulatorConfig.SENSOR_EVENTS, event.equipmentId(), json.write(event))
                    .whenComplete((result, ex) -> count(ex));
        } catch (KafkaException ex) {
            count(ex);
        }
    }

    private void count(Throwable ex) {
        registry.counter("fp.sim.sent", "result", ex == null ? "ok" : "fail").increment();
        if (ex != null) {
            log.warn("이벤트 전송 실패", ex);
        }
    }
}
