package com.avelc.cgc.core.events.world;

import com.avelc.cgc.core.events.GameEvent;
import com.avelc.cgc.shared.models.Vector3d;

public class EntityMoveEvent extends GameEvent {
    private final int entityId;
    private final Vector3d position;
    private final float yaw;
    private final float pitch;
    private final float headYaw;
    private final boolean onGround;
    private final boolean sneaking;
    private final boolean sprinting;

    public EntityMoveEvent(String sessionId, int entityId, Vector3d position, float yaw, float pitch,
                           float headYaw, boolean onGround, boolean sneaking, boolean sprinting) {
        super(sessionId);
        this.entityId = entityId;
        this.position = position;
        this.yaw = yaw;
        this.pitch = pitch;
        this.headYaw = headYaw;
        this.onGround = onGround;
        this.sneaking = sneaking;
        this.sprinting = sprinting;
    }

    public int getEntityId() {
        return entityId;
    }

    public Vector3d getPosition() {
        return position;
    }

    public float getYaw() {
        return yaw;
    }

    public float getPitch() {
        return pitch;
    }

    public float getHeadYaw() {
        return headYaw;
    }

    public boolean isOnGround() {
        return onGround;
    }

    public boolean isSneaking() {
        return sneaking;
    }

    public boolean isSprinting() {
        return sprinting;
    }
}
