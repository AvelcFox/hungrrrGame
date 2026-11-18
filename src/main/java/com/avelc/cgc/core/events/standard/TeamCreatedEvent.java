package com.avelc.cgc.core.events.standard;

import com.avelc.cgc.core.events.GameEvent;

public class TeamCreatedEvent extends GameEvent {
    private final String teamId;
    private final String teamName;

    public TeamCreatedEvent(String sessionId, String teamId, String teamName) {
        super(sessionId);
        this.teamId = teamId;
        this.teamName = teamName;
    }

    public String getTeamId() {
        return teamId;
    }

    public String getTeamName() {
        return teamName;
    }
}
