package com.avelc.mcfeast.core.arena;

import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;

public class SpawnPoint {
    private double x;
    private double y;
    private double z;
    private float yaw;
    private float pitch;
    private String dimension;

    public SpawnPoint() {
        this.x = 0;
        this.y = 100;
        this.z = 0;
        this.yaw = 0;
        this.pitch = 0;
        this.dimension = "minecraft:overworld";
    }

    public SpawnPoint(double x, double y, double z) {
        this(x, y, z, 0.0f, 0.0f, "minecraft:overworld");
    }

    public SpawnPoint(double x, double y, double z, float yaw, float pitch, String dimension) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        this.pitch = pitch;
        this.dimension = dimension != null ? dimension : "minecraft:overworld";
    }

    public static SpawnPoint fromPlayer(ServerPlayerEntity player) {
        return new SpawnPoint(
                player.getX(),
                player.getY(),
                player.getZ(),
                player.getYaw(),
                player.getPitch(),
                player.getServerWorld().getRegistryKey().getValue().toString()
        );
    }

    public void teleport(ServerPlayerEntity player) {
        MinecraftServer server = player.getServer();
        if (server == null) return;

        Identifier dimId = Identifier.of(this.dimension);
        RegistryKey<net.minecraft.world.World> worldKey = RegistryKey.of(RegistryKeys.WORLD, dimId);
        ServerWorld targetWorld = server.getWorld(worldKey);
        if (targetWorld == null) {
            targetWorld = server.getOverworld();
        }

        player.teleport(targetWorld, this.x, this.y, this.z, this.yaw, this.pitch);
    }

    public double getX() { return x; }
    public void setX(double x) { this.x = x; }

    public double getY() { return y; }
    public void setY(double y) { this.y = y; }

    public double getZ() { return z; }
    public void setZ(double z) { this.z = z; }

    public float getYaw() { return yaw; }
    public void setYaw(float yaw) { this.yaw = yaw; }

    public float getPitch() { return pitch; }
    public void setPitch(float pitch) { this.pitch = pitch; }

    public String getDimension() { return dimension; }
    public void setDimension(String dimension) { this.dimension = dimension; }
}
