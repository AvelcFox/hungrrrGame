package com.avelc.cgc.modules.replay.visual;

import com.avelc.cgc.shared.models.Vector3d;
import com.avelc.cgc.shared.utilities.Preconditions;

import java.util.Collections;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class VisualActor {
    private final int entityId;
    private final UUID uuid;
    private final String name;
    private volatile Vector3d position;
    private volatile float yaw;
    private volatile float pitch;
    private volatile float headYaw;
    private volatile boolean sneaking;
    private volatile boolean sprinting;
    private volatile boolean alive = true;
    private final Map<String, String> equipment = new ConcurrentHashMap<>();

    public VisualActor(int entityId, UUID uuid, String name, Vector3d position) {
        this.entityId = entityId;
        this.uuid = Preconditions.checkNotNull(uuid, "uuid cannot be null");
        this.name = Preconditions.checkNotNull(name, "name cannot be null");
        this.position = position != null ? position : Vector3d.ZERO;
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

    public Vector3d getPosition() {
        return position;
    }

    public void setPosition(Vector3d position) {
        this.position = position != null ? position : Vector3d.ZERO;
    }

    public float getYaw() {
        return yaw;
    }

    public void setYaw(float yaw) {
        this.yaw = yaw;
    }

    public float getPitch() {
        return pitch;
    }

    public void setPitch(float pitch) {
        this.pitch = pitch;
    }

    public float getHeadYaw() {
        return headYaw;
    }

    public void setHeadYaw(float headYaw) {
        this.headYaw = headYaw;
    }

    public boolean isSneaking() {
        return sneaking;
    }

    public void setSneaking(boolean sneaking) {
        this.sneaking = sneaking;
    }

    public boolean isSprinting() {
        return sprinting;
    }

    public void setSprinting(boolean sprinting) {
        this.sprinting = sprinting;
    }

    public boolean isAlive() {
        return alive;
    }

    public void setAlive(boolean alive) {
        this.alive = alive;
    }

    public void setEquipment(String slot, String itemId) {
        if (itemId == null) {
            equipment.remove(slot);
        } else {
            equipment.put(slot, itemId);
        }
    }

    public Map<String, String> getEquipment() {
        return Collections.unmodifiableMap(equipment);
    }
}
