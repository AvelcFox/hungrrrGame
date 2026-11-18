package com.avelc.cgc.core.events;

import com.avelc.cgc.shared.utilities.IdGenerator;

import java.io.Serializable;
import java.util.UUID;

public abstract class GameEvent implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String eventId;
    private final String sessionId;
    private final long timestamp;
    private final long sequenceNumber;

    public GameEvent(String sessionId) {
        this(UUID.randomUUID().toString(), sessionId, System.currentTimeMillis(), IdGenerator.nextSequenceNumber());
    }

    public GameEvent(String eventId, String sessionId, long timestamp, long sequenceNumber) {
        this.eventId = eventId;
        this.sessionId = sessionId;
        this.timestamp = timestamp;
        this.sequenceNumber = sequenceNumber;
    }

    public String getEventId() {
        return eventId;
    }

    public String getSessionId() {
        return sessionId;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public long getSequenceNumber() {
        return sequenceNumber;
    }

    public String getTypeName() {
        return getClass().getSimpleName();
    }

    public boolean isRecordable() {
        return true;
    }

    @Override
    public String toString() {
        return getTypeName() + "{" +
                "id='" + eventId + '\'' +
                ", session='" + sessionId + '\'' +
                ", time=" + timestamp +
                ", seq=" + sequenceNumber +
                '}';
    }
}
