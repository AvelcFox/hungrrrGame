package com.avelc.cgc.core.state;

import com.avelc.cgc.shared.models.Vector3d;

import java.io.Serializable;
import java.util.*;

public class WorldSnapshot implements Serializable {
    private static final long serialVersionUID = 1L;

    private final long timestampMs;
    private final Map<String, String> modifiedBlocks; // "x,y,z" -> blockState
    private final Map<Integer, EntityRecord> entities;

    public WorldSnapshot(long timestampMs, Map<String, String> modifiedBlocks, Map<Integer, EntityRecord> entities) {
        this.timestampMs = timestampMs;
        this.modifiedBlocks = modifiedBlocks != null ? new HashMap<>(modifiedBlocks) : new HashMap<>();
        this.entities = entities != null ? new HashMap<>(entities) : new HashMap<>();
    }

    public long getTimestampMs() {
        return timestampMs;
    }

    public Map<String, String> getModifiedBlocks() {
        return Collections.unmodifiableMap(modifiedBlocks);
    }

    public Map<Integer, EntityRecord> getEntities() {
        return Collections.unmodifiableMap(entities);
    }

    public static class EntityRecord implements Serializable {
        private static final long serialVersionUID = 1L;

        private final int entityId;
        private final UUID uuid;
        private final String name;
        private final String entityType;
        private final Vector3d position;
        private final float yaw;
        private final float pitch;
        private final float headYaw;
        private final boolean sneaking;
        private final boolean sprinting;
        private final Map<String, String> equipment; // slot -> itemId

        public EntityRecord(int entityId, UUID uuid, String name, String entityType,
                            Vector3d position, float yaw, float pitch, float headYaw,
                            boolean sneaking, boolean sprinting, Map<String, String> equipment) {
            this.entityId = entityId;
            this.uuid = uuid;
            this.name = name;
            this.entityType = entityType;
            this.position = position;
            this.yaw = yaw;
            this.pitch = pitch;
            this.headYaw = headYaw;
            this.sneaking = sneaking;
            this.sprinting = sprinting;
            this.equipment = equipment != null ? new HashMap<>(equipment) : new HashMap<>();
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

        public float getHeadYaw() {
            return headYaw;
        }

        public boolean isSneaking() {
            return sneaking;
        }

        public boolean isSprinting() {
            return sprinting;
        }

        public Map<String, String> getEquipment() {
            return Collections.unmodifiableMap(equipment);
        }
    }
}
