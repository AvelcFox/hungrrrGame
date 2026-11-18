package com.avelc.cgc.core.events.world;

import com.avelc.cgc.core.events.GameEvent;

public class EntityDespawnEvent extends GameEvent {
    private final int entityId;

    public EntityDespawnEvent(String sessionId, int entityId) {
        super(sessionId);
        this.entityId = entityId;
    }

    public int getEntityId() {
        return entityId;
    }
}
