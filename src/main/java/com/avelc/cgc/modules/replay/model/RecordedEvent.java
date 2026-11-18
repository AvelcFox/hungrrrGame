package com.avelc.cgc.modules.replay.model;

import java.io.Serializable;

public class RecordedEvent implements Serializable, Comparable<RecordedEvent> {
    private static final long serialVersionUID = 1L;

    private final String eventId;
    private final String sessionId;
    private final long timestampMs; // relative to match start
    private final long sequenceNumber;
    private final String eventType;
    private final byte[] payload;

    public RecordedEvent(String eventId, String sessionId, long timestampMs, long sequenceNumber, String eventType, byte[] payload) {
        this.eventId = eventId;
        this.sessionId = sessionId;
        this.timestampMs = timestampMs;
        this.sequenceNumber = sequenceNumber;
        this.eventType = eventType;
        this.payload = payload != null ? payload : new byte[0];
    }

    public String getEventId() {
        return eventId;
    }

    public String getSessionId() {
        return sessionId;
    }

    public long getTimestampMs() {
        return timestampMs;
    }

    public long getSequenceNumber() {
        return sequenceNumber;
    }

    public String getEventType() {
        return eventType;
    }

    public byte[] getPayload() {
        return payload;
    }

    @Override
    public int compareTo(RecordedEvent other) {
        int cmp = Long.compare(this.timestampMs, other.timestampMs);
        if (cmp != 0) return cmp;
        return Long.compare(this.sequenceNumber, other.sequenceNumber);
    }
}
