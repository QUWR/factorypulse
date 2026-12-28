package com.factorypulse.ingest;

public record FailedEvent(long id, String eventKey, String payload) {
}
