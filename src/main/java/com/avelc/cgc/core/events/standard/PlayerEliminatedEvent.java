package com.avelc.cgc.core.events.standard;

import com.avelc.cgc.core.events.GameEvent;

import java.util.UUID;

public class PlayerEliminatedEvent extends GameEvent {
    private final UUID playerId;
    private final String teamId;
    private final String reason;

    public PlayerEliminatedEvent(String sessionId, UUID playerId, String teamId, String reason) {
        super(sessionId);
        this.playerId = playerId;
        this.teamId = teamId;
        this.reason = reason;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public String getTeamId() {
        return teamId;
    }

    public String getReason() {
        return reason;
    }
}
