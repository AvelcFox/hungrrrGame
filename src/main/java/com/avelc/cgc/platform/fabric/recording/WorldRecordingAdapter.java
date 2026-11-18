package com.avelc.cgc.platform.fabric.recording;

import com.avelc.cgc.core.events.world.*;
import com.avelc.cgc.core.sessions.GameSession;
import com.avelc.cgc.shared.contracts.Cleanable;
import com.avelc.cgc.shared.contracts.Tickable;
import com.avelc.cgc.shared.models.Vector3d;
import com.avelc.cgc.shared.utilities.Preconditions;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class WorldRecordingAdapter implements Tickable, Cleanable {
    private final GameSession session;
    private MinecraftServer server;

    private static class PlayerTrackedState {
        Vector3d lastPos = Vector3d.ZERO;
        float lastYaw = 0f;
        float lastPitch = 0f;
        boolean lastSneaking = false;
        boolean lastSprinting = false;
        Map<String, String> lastEquipment = new HashMap<>();
    }

    private final Map<UUID, PlayerTrackedState> trackedPlayers = new ConcurrentHashMap<>();

    public WorldRecordingAdapter(GameSession session) {
        this.session = Preconditions.checkNotNull(session, "session cannot be null");
    }

    public void setServer(MinecraftServer server) {
        this.server = server;
    }

    @Override
    public void tick() {
        if (server == null || !session.getState().isInProgress()) return;

        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            UUID uuid = player.getUuid();
            PlayerTrackedState state = trackedPlayers.computeIfAbsent(uuid, k -> new PlayerTrackedState());

            Vector3d currentPos = new Vector3d(player.getX(), player.getY(), player.getZ());
            float yaw = player.getYaw();
            float pitch = player.getPitch();
            float headYaw = player.getHeadYaw();
            boolean sneaking = player.isSneaking();
            boolean sprinting = player.isSprinting();

            // Threshold checking: position displacement > 0.005 or rotation delta > 0.5 degrees
            double posDelta = currentPos.distanceSquared(state.lastPos);
            boolean rotDelta = Math.abs(yaw - state.lastYaw) > 0.5f || Math.abs(pitch - state.lastPitch) > 0.5f;
            boolean stateDelta = sneaking != state.lastSneaking || sprinting != state.lastSprinting;

            if (posDelta > 0.000025 || rotDelta || stateDelta) {
                state.lastPos = currentPos;
                state.lastYaw = yaw;
                state.lastPitch = pitch;
                state.lastSneaking = sneaking;
                state.lastSprinting = sprinting;

                session.getEventBus().dispatch(new EntityMoveEvent(
                        session.getId(),
                        player.getId(),
                        currentPos,
                        yaw,
                        pitch,
                        headYaw,
                        player.isOnGround(),
                        sneaking,
                        sprinting
                ));
            }

            // Check equipment changes
            checkEquipmentSlot(player, state, EquipmentSlot.MAINHAND, "MAINHAND");
            checkEquipmentSlot(player, state, EquipmentSlot.OFFHAND, "OFFHAND");
            checkEquipmentSlot(player, state, EquipmentSlot.HEAD, "HEAD");
            checkEquipmentSlot(player, state, EquipmentSlot.CHEST, "CHEST");
            checkEquipmentSlot(player, state, EquipmentSlot.LEGS, "LEGS");
            checkEquipmentSlot(player, state, EquipmentSlot.FEET, "FEET");
        }
    }

    private void checkEquipmentSlot(ServerPlayerEntity player, PlayerTrackedState state, EquipmentSlot slot, String slotName) {
        ItemStack stack = player.getEquippedStack(slot);
        String itemId = stack.isEmpty() ? "minecraft:air" : stack.getItem().toString();
        String lastItem = state.lastEquipment.get(slotName);

        if (!itemId.equals(lastItem)) {
            state.lastEquipment.put(slotName, itemId);
            session.getEventBus().dispatch(new EntityEquipmentEvent(
                    session.getId(),
                    player.getId(),
                    slotName,
                    itemId,
                    stack.getCount()
            ));
        }
    }

    public void recordBlockChange(int x, int y, int z, String newBlockId, String oldBlockId) {
        if (!session.getState().isInProgress()) return;
        session.getEventBus().dispatch(new BlockChangeEvent(
                session.getId(),
                x, y, z,
                newBlockId != null ? newBlockId : "minecraft:air",
                oldBlockId != null ? oldBlockId : "minecraft:air"
        ));
    }

    public void recordEntitySpawn(int entityId, UUID uuid, String name, String entityType, Vector3d pos, float yaw, float pitch) {
        if (!session.getState().isInProgress()) return;
        session.getEventBus().dispatch(new EntitySpawnEvent(
                session.getId(),
                entityId, uuid, name, entityType, pos, yaw, pitch
        ));
    }

    public void recordEntityDespawn(int entityId) {
        if (!session.getState().isInProgress()) return;
        session.getEventBus().dispatch(new EntityDespawnEvent(session.getId(), entityId));
    }

    public void recordEntityAnimation(int entityId, int animationId) {
        if (!session.getState().isInProgress()) return;
        session.getEventBus().dispatch(new EntityAnimationEvent(session.getId(), entityId, animationId));
    }

    public void recordSound(String soundId, Vector3d pos, float volume, float pitch) {
        if (!session.getState().isInProgress()) return;
        session.getEventBus().dispatch(new WorldSoundEvent(session.getId(), soundId, pos, volume, pitch));
    }

    @Override
    public void cleanup() {
        trackedPlayers.clear();
        this.server = null;
    }
}
