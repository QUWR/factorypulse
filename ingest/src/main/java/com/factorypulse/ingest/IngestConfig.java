package com.factorypulse.ingest;

import com.factorypulse.common.EventJson;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class IngestConfig {

    @Bean
    EventJson eventJson() {
        return new EventJson();
    }
}
