package com.avelc.cgc.modules.replay.model;

import com.avelc.cgc.core.state.GameStateSnapshot;

import java.io.Serializable;

public class RecordedSnapshot implements Serializable, Comparable<RecordedSnapshot> {
    private static final long serialVersionUID = 1L;

    private final String sessionId;
    private final long timestampMs; // relative to match start
    private final long sequenceNumber;
    private final GameStateSnapshot snapshot;

    public RecordedSnapshot(String sessionId, long timestampMs, long sequenceNumber, GameStateSnapshot snapshot) {
        this.sessionId = sessionId;
        this.timestampMs = timestampMs;
        this.sequenceNumber = sequenceNumber;
        this.snapshot = snapshot;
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

    public GameStateSnapshot getSnapshot() {
        return snapshot;
    }

    @Override
    public int compareTo(RecordedSnapshot other) {
        int cmp = Long.compare(this.timestampMs, other.timestampMs);
        if (cmp != 0) return cmp;
        return Long.compare(this.sequenceNumber, other.sequenceNumber);
    }
}
