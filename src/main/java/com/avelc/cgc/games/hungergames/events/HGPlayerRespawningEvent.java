package com.avelc.cgc.games.hungergames.events;

import com.avelc.cgc.core.events.GameEvent;

import java.util.UUID;

public class HGPlayerRespawningEvent extends GameEvent {
    private final UUID playerId;
    private final String teamId;
    private final int secondsRemaining;

    public HGPlayerRespawningEvent(String sessionId, UUID playerId, String teamId, int secondsRemaining) {
        super(sessionId);
        this.playerId = playerId;
        this.teamId = teamId;
        this.secondsRemaining = secondsRemaining;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public String getTeamId() {
        return teamId;
    }

    public int getSecondsRemaining() {
        return secondsRemaining;
    }
}
