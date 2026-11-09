package com.avelc.mcfeast.core.arena;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;
import net.minecraft.world.border.WorldBorder;

public class ArenaManager {
    private final MinecraftServer server;

    public ArenaManager(MinecraftServer server) {
        this.server = server;
    }

    public void configureBorder(double centerX, double centerZ, double size) {
        ServerWorld overworld = server.getOverworld();
        if (overworld == null) return;

        WorldBorder border = overworld.getWorldBorder();
        border.setCenter(centerX, centerZ);
        border.setSize(size);
    }

    public void shrinkBorder(double targetSize, long durationSeconds) {
        ServerWorld overworld = server.getOverworld();
        if (overworld == null) return;

        WorldBorder border = overworld.getWorldBorder();
        border.interpolateSize(border.getSize(), targetSize, durationSeconds * 1000L);
    }

    public void resetBorder() {
        ServerWorld overworld = server.getOverworld();
        if (overworld == null) return;

        WorldBorder border = overworld.getWorldBorder();
        border.setCenter(0, 0);
        border.setSize(59999968.0);
    }

    public void purgeNetherPlayers() {
        ServerWorld nether = server.getWorld(World.NETHER);
        if (nether == null) return;

        for (ServerPlayerEntity player : nether.getPlayers()) {
            player.sendMessage(Text.literal("⛔ Вы не успели покинуть Нижний мир и погибли!").formatted(Formatting.RED, Formatting.BOLD), false);
            player.kill();
        }
    }
}
