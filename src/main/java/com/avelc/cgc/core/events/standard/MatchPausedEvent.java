package com.avelc.cgc.core.events.standard;

import com.avelc.cgc.core.events.GameEvent;

public class MatchPausedEvent extends GameEvent {
    private final String reason;

    public MatchPausedEvent(String sessionId, String reason) {
        super(sessionId);
        this.reason = reason;
    }

    public String getReason() {
        return reason;
    }
}
