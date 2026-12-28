package com.factorypulse.ingest;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@JdbcTest
@Testcontainers
@Import(FailedEventRepository.class)
public class FailedEventRepositoryTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer(
            DockerImageName.parse("timescale/timescaledb:latest-pg17")
                    .asCompatibleSubstituteFor("postgres"));

    @Autowired
    private FailedEventRepository repository;

    @Test
    void NEW만_꺼내고_표시하면_더_안_나온다() {
        repository.save("EQ-0001", "살릴 것", "DB 꺼짐", FailedEventStatus.NEW);
        repository.save(null, "버릴 것", "깨진 JSON", FailedEventStatus.DISCARDED);

        List<FailedEvent> events = repository.findNew();

        assertThat(events).hasSize(1);
        assertThat(events.get(0).payload()).isEqualTo("살릴 것");

        repository.markReplayed(events.get(0).id());                 // 꺼낸 이벤트의 번호
        assertThat(repository.findNew()).isEmpty();
    }
}
