package com.factorypulse.common;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

public class EventJson {
    private final JsonMapper mapper = JsonMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_NULL_CREATOR_PROPERTIES)  // 빠졌거나 null이면 오류
            .build();

    public String write(SensorEvent event) {
        return mapper.writeValueAsString(event);
    }

    public String write(Alarm alarm) {return mapper.writeValueAsString(alarm);}

    public SensorEvent read(String json) {
        try {
            return mapper.readValue(json, SensorEvent.class);
        } catch (JacksonException e) {
            throw new InvalidEventException(e.getMessage(), e);
        }
    }
}
