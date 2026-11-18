package com.avelc.cgc.core.events.world;

import com.avelc.cgc.core.events.GameEvent;

public class EntityEquipmentEvent extends GameEvent {
    private final int entityId;
    private final String slot; // "MAINHAND", "OFFHAND", "HEAD", "CHEST", "LEGS", "FEET"
    private final String itemId;
    private final int count;

    public EntityEquipmentEvent(String sessionId, int entityId, String slot, String itemId, int count) {
        super(sessionId);
        this.entityId = entityId;
        this.slot = slot;
        this.itemId = itemId;
        this.count = count;
    }

    public int getEntityId() {
        return entityId;
    }

    public String getSlot() {
        return slot;
    }

    public String getItemId() {
        return itemId;
    }

    public int getCount() {
        return count;
    }
}
