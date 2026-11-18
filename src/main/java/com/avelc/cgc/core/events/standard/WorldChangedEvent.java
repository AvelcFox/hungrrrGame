package com.avelc.cgc.core.events.standard;

import com.avelc.cgc.core.events.GameEvent;

public class WorldChangedEvent extends GameEvent {
    private final String worldName;
    private final String changeType;
    private final String details;

    public WorldChangedEvent(String sessionId, String worldName, String changeType, String details) {
        super(sessionId);
        this.worldName = worldName;
        this.changeType = changeType;
        this.details = details;
    }

    public String getWorldName() {
        return worldName;
    }

    public String getChangeType() {
        return changeType;
    }

    public String getDetails() {
        return details;
    }
}
