package com.avelc.mcfeast.core.arena;

import net.minecraft.block.Blocks;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

public class SpawnPoint {
    private double x;
    private double y;
    private double z;
    private float yaw;
    private float pitch;
    private String dimension;

    public SpawnPoint() {
        this.x = 0.5;
        this.y = 65.0;
        this.z = 0.5;
        this.yaw = 0;
        this.pitch = 0;
        this.dimension = "mcfeast:lobby";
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

        Identifier dimId = Identifier.tryParse(this.dimension);
        RegistryKey<World> worldKey = dimId != null ? RegistryKey.of(RegistryKeys.WORLD, dimId) : World.OVERWORLD;
        ServerWorld targetWorld = server.getWorld(worldKey);
        if (targetWorld == null) {
            targetWorld = server.getOverworld();
        }

        double finalY = this.y;
        boolean isLobby = targetWorld.getRegistryKey().getValue().getPath().equals("lobby");
        int bx = (int) Math.floor(this.x);
        int by = (int) Math.floor(this.y);
        int bz = (int) Math.floor(this.z);

        BlockPos feetPos = new BlockPos(bx, by, bz);
        BlockPos headPos = feetPos.up();
        BlockPos groundPos = feetPos.down();

        boolean feetPassable = targetWorld.getBlockState(feetPos).getCollisionShape(targetWorld, feetPos).isEmpty();
        boolean headPassable = targetWorld.getBlockState(headPos).getCollisionShape(targetWorld, headPos).isEmpty();
        boolean hasGround = !targetWorld.getBlockState(groundPos).getCollisionShape(targetWorld, groundPos).isEmpty();

        if (feetPassable && headPassable && hasGround) {
            finalY = this.y;
        } else {
            BlockPos scan = feetPos;
            boolean foundFloor = false;
            for (int i = 0; i < 8; i++) {
                BlockPos below = scan.down();
                if (!targetWorld.getBlockState(below).getCollisionShape(targetWorld, below).isEmpty()) {
                    if (targetWorld.getBlockState(scan).getCollisionShape(targetWorld, scan).isEmpty()
                            && targetWorld.getBlockState(scan.up()).getCollisionShape(targetWorld, scan.up()).isEmpty()) {
                        finalY = scan.getY();
                        foundFloor = true;
                        break;
                    }
                }
                scan = scan.down();
            }

            if (!foundFloor) {
                int topY = targetWorld.getTopY(Heightmap.Type.MOTION_BLOCKING, bx, bz);
                if (topY > targetWorld.getBottomY()) {
                    finalY = topY;
                } else if (isLobby) {
                    for (int px = -4; px <= 4; px++) {
                        for (int pz = -4; pz <= 4; pz++) {
                            targetWorld.setBlockState(new BlockPos(px, 64, pz), Blocks.SMOOTH_QUARTZ.getDefaultState());
                        }
                    }
                    finalY = 65.0;
                }
            }
        }

        player.fallDistance = 0f;
        player.setVelocity(0, 0, 0);
        player.teleport(targetWorld, this.x, finalY, this.z, this.yaw, this.pitch);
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
