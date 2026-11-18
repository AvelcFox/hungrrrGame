package com.avelc.cgc.core.events.standard;

import com.avelc.cgc.core.events.GameEvent;

import java.util.UUID;

public class PlayerJoinedEvent extends GameEvent {
    private final UUID playerId;
    private final String playerName;

    public PlayerJoinedEvent(String sessionId, UUID playerId, String playerName) {
        super(sessionId);
        this.playerId = playerId;
        this.playerName = playerName;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public String getPlayerName() {
        return playerName;
    }
}
