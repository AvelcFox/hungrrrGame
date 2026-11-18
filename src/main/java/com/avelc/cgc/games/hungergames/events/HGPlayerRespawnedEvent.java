package com.avelc.cgc.games.hungergames.events;

import com.avelc.cgc.core.events.GameEvent;
import com.avelc.cgc.shared.models.Vector3d;

import java.util.UUID;

public class HGPlayerRespawnedEvent extends GameEvent {
    private final UUID playerId;
    private final String teamId;
    private final Vector3d respawnLocation;

    public HGPlayerRespawnedEvent(String sessionId, UUID playerId, String teamId, Vector3d respawnLocation) {
        super(sessionId);
        this.playerId = playerId;
        this.teamId = teamId;
        this.respawnLocation = respawnLocation;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public String getTeamId() {
        return teamId;
    }

    public Vector3d getRespawnLocation() {
        return respawnLocation;
    }
}
