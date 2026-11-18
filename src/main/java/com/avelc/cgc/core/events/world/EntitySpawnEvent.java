package com.avelc.cgc.core.events.world;

import com.avelc.cgc.core.events.GameEvent;
import com.avelc.cgc.shared.models.Vector3d;

import java.util.UUID;

public class EntitySpawnEvent extends GameEvent {
    private final int entityId;
    private final UUID uuid;
    private final String name;
    private final String entityType;
    private final Vector3d position;
    private final float yaw;
    private final float pitch;

    public EntitySpawnEvent(String sessionId, int entityId, UUID uuid, String name, String entityType,
                            Vector3d position, float yaw, float pitch) {
        super(sessionId);
        this.entityId = entityId;
        this.uuid = uuid;
        this.name = name;
        this.entityType = entityType;
        this.position = position;
        this.yaw = yaw;
        this.pitch = pitch;
    }

    public int getEntityId() {
        return entityId;
    }

    public UUID getUuid() {
        return uuid;
    }

    public String getName() {
        return name;
    }

    public String getEntityType() {
        return entityType;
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
}
