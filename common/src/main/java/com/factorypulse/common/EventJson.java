package com.factorypulse.common;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

public class EventJson {
    private final JsonMapper mapper = JsonMapper.builder().build();

    public String write(SensorEvent event) {
        return mapper.writeValueAsString(event);
    }

    public SensorEvent read(String json) {
        try {
            return mapper.readValue(json, SensorEvent.class);
        } catch (JacksonException e) {
            throw new InvalidEventException(e.getMessage(), e);
        }
    }
}
