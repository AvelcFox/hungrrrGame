package com.avelc.cgc.core.events.standard;

import com.avelc.cgc.core.events.GameEvent;

public class MatchStartedEvent extends GameEvent {
    public MatchStartedEvent(String sessionId) {
        super(sessionId);
    }
}
