package com.avelc.cgc.core.events.world;

import com.avelc.cgc.core.events.GameEvent;

public class EntityAnimationEvent extends GameEvent {
    public static final int SWING_MAIN_HAND = 0;
    public static final int TAKE_DAMAGE = 1;
    public static final int LEAVE_BED = 2;
    public static final int SWING_OFF_HAND = 3;
    public static final int CRITICAL_HIT = 4;
    public static final int MAGIC_CRITICAL_HIT = 5;

    private final int entityId;
    private final int animationId;

    public EntityAnimationEvent(String sessionId, int entityId, int animationId) {
        super(sessionId);
        this.entityId = entityId;
        this.animationId = animationId;
    }

    public int getEntityId() {
        return entityId;
    }

    public int getAnimationId() {
        return animationId;
    }
}
