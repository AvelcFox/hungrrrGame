package com.avelc.cgc.modules.replay.export.mcpr;

import com.avelc.cgc.shared.models.Vector3d;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

public final class McprPacketFactory {
    // Protocol 767 (Minecraft 1.21.1) S2C packet IDs
    public static final int PACKET_SPAWN_ENTITY = 0x01;
    public static final int PACKET_ANIMATION = 0x03;
    public static final int PACKET_BLOCK_UPDATE = 0x09;
    public static final int PACKET_REMOVE_ENTITIES = 0x40;
    public static final int PACKET_PLAYER_INFO_UPDATE = 0x3E;
    public static final int PACKET_ENTITY_POSITION = 0x1D;
    public static final int PACKET_SET_HEAD_ROTATION = 0x46;

    public static final int ENTITY_TYPE_PLAYER = 135; // Player entity type in 1.21.1

    private McprPacketFactory() {}

    public static McprPacket createPlayerInfoAdd(int timestampMs, UUID uuid, String name) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        VarIntUtil.writeVarInt(baos, PACKET_PLAYER_INFO_UPDATE);

        // Actions mask: bit 0 = ADD_PLAYER (0x01), bit 3 = UPDATE_LISTED (0x08), bit 2 = UPDATE_GAME_MODE (0x04)
        baos.write(0x01 | 0x04 | 0x08);

        // Player count = 1
        VarIntUtil.writeVarInt(baos, 1);

        // UUID (16 bytes)
        writeUuid(baos, uuid);

        // Name (VarInt length + utf8 bytes)
        writeString(baos, name);

        // Properties count = 0
        VarIntUtil.writeVarInt(baos, 0);

        // Gamemode = 0 (Survival)
        VarIntUtil.writeVarInt(baos, 0);

        // Listed = true
        baos.write(1);

        // Ping = 0
        VarIntUtil.writeVarInt(baos, 0);

        // Display name present = false
        baos.write(0);

        return new McprPacket(timestampMs, baos.toByteArray());
    }

    public static McprPacket createSpawnPlayerEntity(int timestampMs, int entityId, UUID uuid, Vector3d pos, float yaw, float pitch) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        DataOutputStream dos = new DataOutputStream(baos);

        VarIntUtil.writeVarInt(baos, PACKET_SPAWN_ENTITY);
        VarIntUtil.writeVarInt(baos, entityId);
        writeUuid(baos, uuid);
        VarIntUtil.writeVarInt(baos, ENTITY_TYPE_PLAYER);

        dos.writeDouble(pos.getX());
        dos.writeDouble(pos.getY());
        dos.writeDouble(pos.getZ());

        dos.writeByte((byte) (pitch * 256.0f / 360.0f));
        dos.writeByte((byte) (yaw * 256.0f / 360.0f));
        dos.writeByte((byte) (yaw * 256.0f / 360.0f)); // head yaw

        VarIntUtil.writeVarInt(baos, 0); // data = 0

        dos.writeShort(0); // vel x
        dos.writeShort(0); // vel y
        dos.writeShort(0); // vel z

        return new McprPacket(timestampMs, baos.toByteArray());
    }

    public static McprPacket createEntityPosition(int timestampMs, int entityId, Vector3d pos, float yaw, float pitch, boolean onGround) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        DataOutputStream dos = new DataOutputStream(baos);

        VarIntUtil.writeVarInt(baos, PACKET_ENTITY_POSITION);
        VarIntUtil.writeVarInt(baos, entityId);

        dos.writeDouble(pos.getX());
        dos.writeDouble(pos.getY());
        dos.writeDouble(pos.getZ());

        dos.writeShort(0); // velocity x
        dos.writeShort(0); // velocity y
        dos.writeShort(0); // velocity z

        dos.writeByte((byte) (yaw * 256.0f / 360.0f));
        dos.writeByte((byte) (pitch * 256.0f / 360.0f));
        dos.writeBoolean(onGround);

        return new McprPacket(timestampMs, baos.toByteArray());
    }

    public static McprPacket createBlockUpdate(int timestampMs, int x, int y, int z, int blockStateId) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        DataOutputStream dos = new DataOutputStream(baos);

        VarIntUtil.writeVarInt(baos, PACKET_BLOCK_UPDATE);

        // Position: 26 bits X, 26 bits Z, 12 bits Y
        long packedPos = (((long) x & 0x3FFFFFF) << 38) | (((long) z & 0x3FFFFFF) << 12) | ((long) y & 0xFFF);
        dos.writeLong(packedPos);

        VarIntUtil.writeVarInt(baos, blockStateId);

        return new McprPacket(timestampMs, baos.toByteArray());
    }

    public static McprPacket createDestroyEntity(int timestampMs, int entityId) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        VarIntUtil.writeVarInt(baos, PACKET_REMOVE_ENTITIES);
        VarIntUtil.writeVarInt(baos, 1);
        VarIntUtil.writeVarInt(baos, entityId);
        return new McprPacket(timestampMs, baos.toByteArray());
    }

    public static McprPacket createAnimation(int timestampMs, int entityId, int animationId) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        VarIntUtil.writeVarInt(baos, PACKET_ANIMATION);
        VarIntUtil.writeVarInt(baos, entityId);
        baos.write(animationId);
        return new McprPacket(timestampMs, baos.toByteArray());
    }

    private static void writeUuid(ByteArrayOutputStream baos, UUID uuid) throws IOException {
        DataOutputStream dos = new DataOutputStream(baos);
        dos.writeLong(uuid.getMostSignificantBits());
        dos.writeLong(uuid.getLeastSignificantBits());
    }

    private static void writeString(ByteArrayOutputStream baos, String s) throws IOException {
        byte[] bytes = s.getBytes(StandardCharsets.UTF_8);
        VarIntUtil.writeVarInt(baos, bytes.length);
        baos.write(bytes);
    }
}
