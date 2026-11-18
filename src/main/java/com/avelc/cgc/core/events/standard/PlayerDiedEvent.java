package com.avelc.cgc.core.events.standard;

import com.avelc.cgc.core.events.GameEvent;

import java.util.UUID;

public class PlayerDiedEvent extends GameEvent {
    private final UUID victimId;
    private final UUID killerId;
    private final String deathMessage;

    public PlayerDiedEvent(String sessionId, UUID victimId, UUID killerId, String deathMessage) {
        super(sessionId);
        this.victimId = victimId;
        this.killerId = killerId;
        this.deathMessage = deathMessage;
    }

    public UUID getVictimId() {
        return victimId;
    }

    public UUID getKillerId() {
        return killerId;
    }

    public String getDeathMessage() {
        return deathMessage;
    }
}
