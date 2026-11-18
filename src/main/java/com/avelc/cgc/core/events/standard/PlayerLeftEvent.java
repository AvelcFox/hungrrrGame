package com.avelc.cgc.core.events.standard;

import com.avelc.cgc.core.events.GameEvent;

import java.util.UUID;

public class PlayerLeftEvent extends GameEvent {
    private final UUID playerId;
    private final String playerName;
    private final String reason;

    public PlayerLeftEvent(String sessionId, UUID playerId, String playerName, String reason) {
        super(sessionId);
        this.playerId = playerId;
        this.playerName = playerName;
        this.reason = reason;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public String getPlayerName() {
        return playerName;
    }

    public String getReason() {
        return reason;
    }
}
