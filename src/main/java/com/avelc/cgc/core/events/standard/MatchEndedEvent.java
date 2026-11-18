package com.avelc.cgc.core.events.standard;

import com.avelc.cgc.core.events.GameEvent;

public class MatchEndedEvent extends GameEvent {
    private final String winnerId;
    private final String reason;

    public MatchEndedEvent(String sessionId, String winnerId, String reason) {
        super(sessionId);
        this.winnerId = winnerId;
        this.reason = reason;
    }

    public String getWinnerId() {
        return winnerId;
    }

    public String getReason() {
        return reason;
    }
}
