package com.avelc.cgc.core.events.standard;

import com.avelc.cgc.core.events.GameEvent;

public class MatchCreatedEvent extends GameEvent {
    private final String gameType;

    public MatchCreatedEvent(String sessionId, String gameType) {
        super(sessionId);
        this.gameType = gameType;
    }

    public String getGameType() {
        return gameType;
    }
}
