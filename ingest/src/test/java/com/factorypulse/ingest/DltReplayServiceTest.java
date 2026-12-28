package com.factorypulse.ingest;

import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.mockito.Mockito.*;

class DltReplayServiceTest {

    private final FailedEventRepository repository = mock(FailedEventRepository.class);
    @SuppressWarnings("unchecked")
    private final KafkaTemplate<String, String> kafkaTemplate = mock(KafkaTemplate.class);
    private final DltReplayService service = new DltReplayService(repository, kafkaTemplate);

    private final FailedEvent event = new FailedEvent(1L, "EQ-0001", "{}");

    @Test
    void 보낸_뒤에_REPLAYED로_표시한다() {
        when(repository.findNew()).thenReturn(List.of(event));
        when(kafkaTemplate.send("sensor-events", "EQ-0001", "{}"))
                .thenReturn(CompletableFuture.completedFuture(null));   // 전송 성공

        int replayed = service.replay();


        assertThat(replayed).isEqualTo(1);
        InOrder order = inOrder(kafkaTemplate, repository);             // 순서까지 확인
        order.verify(kafkaTemplate).send("sensor-events", "EQ-0001", "{}");
        order.verify(repository).markReplayed(1L);
    }

    @Test
    void 보내기에_실패하면_표시하지_않는다() {
        when(repository.findNew()).thenReturn(List.of(event));
        when(kafkaTemplate.send("sensor-events", "EQ-0001", "{}"))
                .thenReturn(CompletableFuture.failedFuture(new RuntimeException("Kafka 꺼짐")));

        assertThatThrownBy(service::replay).isInstanceOf(CompletionException.class);

        verify(repository, never()).markReplayed(anyLong());
    }
}
