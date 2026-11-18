package com.avelc.cgc.core.events.standard;

import com.avelc.cgc.core.events.GameEvent;
import com.avelc.cgc.shared.models.Vector3d;

import java.util.UUID;

public class PlayerRespawnedEvent extends GameEvent {
    private final UUID playerId;
    private final Vector3d respawnLocation;

    public PlayerRespawnedEvent(String sessionId, UUID playerId, Vector3d respawnLocation) {
        super(sessionId);
        this.playerId = playerId;
        this.respawnLocation = respawnLocation;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public Vector3d getRespawnLocation() {
        return respawnLocation;
    }
}
