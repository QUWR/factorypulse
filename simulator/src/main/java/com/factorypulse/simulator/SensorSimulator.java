package com.factorypulse.simulator;

import com.factorypulse.common.EventJson;
import com.factorypulse.common.SensorEvent;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.KafkaException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicLongArray;

@Component
@ConditionalOnProperty(name = "fp.sim.enabled", havingValue = "true", matchIfMissing = true)
public class SensorSimulator {

    private static final Logger log = LoggerFactory.getLogger(SensorSimulator.class);

    private final KafkaTemplate<String, String> kafka;
    private final EventJson json;
    private final SensorEventFactory factory;
    private final SimulatorProperties props;
    private final MeterRegistry registry;
    private final TaskScheduler scheduler;
    private final AnomalyGenerator anomalies;

    private final AtomicLongArray seqs;  // 설비마다 따로 세는 번호
    private final UUID runId = UUID.randomUUID();   // 켜질 때 한 번 정하는 실행 번호
    private long tickCount = 0;

    public SensorSimulator(KafkaTemplate<String, String> kafka, EventJson json,
                           SensorEventFactory factory, SimulatorProperties props,
                           MeterRegistry registry, TaskScheduler scheduler,
                           AnomalyGenerator anomalies) {
        this.kafka = kafka;
        this.json = json;
        this.factory = factory;
        this.props = props;
        this.registry = registry;
        this.scheduler = scheduler;
        this.anomalies = anomalies;
        this.seqs = new AtomicLongArray(props.equipmentCount());
    }

    @Scheduled(fixedRate = 1000)
    void tick() {
        int groupNum = (int) (tickCount % props.intervalSeconds());
        tickCount++;
        for (int i = groupNum; i < props.equipmentCount(); i += props.intervalSeconds()) {

            SensorEvent event = factory.create(runId, i, seqs.incrementAndGet(i), anomalies.nextStopped(i), anomalies.nextOverheated(i));
            sendWithFaults(event);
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

    private void sendWithFaults(SensorEvent event) {
        if (hit(props.faults().delayRate())) {
            Instant sendAt = Instant.now().plusSeconds(props.faults().delaySeconds());
            scheduler.schedule(() -> send(event), sendAt);
            registry.counter("fp.sim.fault", "type", "delay").increment();
            return;
        }

        send(event);

        if(hit(props.faults().duplicateRate())){
            send(event);
            registry.counter("fp.sim.fault", "type", "duplicate").increment();
        }
    }

    // rate 확률로 true. 0이면 절대 안 뽑히고, 1이면 항상 뽑힘
    private boolean hit(double rate) {
        return ThreadLocalRandom.current().nextDouble() < rate;
    }

    public LastSeq lastSeq() {
        Map<String, Long> lastSeqs = new LinkedHashMap<>();   // 넣은 순서대로 나옴
        for (int i = 0; i < seqs.length(); i++) {
            lastSeqs.put(SensorEventFactory.equipmentId(i) , seqs.get(i));
        }
        return new LastSeq(runId, lastSeqs);
    }

    public record LastSeq(UUID runId, Map<String, Long> lastSeqs) {
    }
}
