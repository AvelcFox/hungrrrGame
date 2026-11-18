package com.avelc.cgc.core.events.standard;

import com.avelc.cgc.core.events.GameEvent;

public class MatchResumedEvent extends GameEvent {
    public MatchResumedEvent(String sessionId) {
        super(sessionId);
    }
}
