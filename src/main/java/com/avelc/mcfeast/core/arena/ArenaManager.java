package com.avelc.mcfeast.core.arena;

import com.avelc.mcfeast.config.ConfigManager;
import com.avelc.mcfeast.config.HungerGamesConfig;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.minecraft.world.border.WorldBorder;

public class ArenaManager {
    private final MinecraftServer server;

    public ArenaManager(MinecraftServer server) {
        this.server = server;
    }

    public ServerWorld getLobbyWorld() {
        HungerGamesConfig cfg = ConfigManager.getConfig();
        String dim = cfg.lobbyDimension != null ? cfg.lobbyDimension : "minecraft:overworld";
        return resolveWorld(dim, server.getOverworld());
    }

    public ServerWorld getGameWorld() {
        HungerGamesConfig cfg = ConfigManager.getConfig();
        String dim = cfg.gameDimension != null ? cfg.gameDimension : "minecraft:overworld";
        return resolveWorld(dim, server.getOverworld());
    }

    public ServerWorld getGameNetherWorld() {
        HungerGamesConfig cfg = ConfigManager.getConfig();
        String dim = cfg.gameNetherDimension != null ? cfg.gameNetherDimension : "minecraft:the_nether";
        ServerWorld fallback = server.getWorld(World.NETHER);
        return resolveWorld(dim, fallback != null ? fallback : server.getOverworld());
    }

    private ServerWorld resolveWorld(String dimensionId, ServerWorld fallback) {
        if (server == null) return null;
        try {
            Identifier id = Identifier.of(dimensionId);
            RegistryKey<World> key = RegistryKey.of(RegistryKeys.WORLD, id);
            ServerWorld world = server.getWorld(key);
            if (world != null) {
                return world;
            }
        } catch (Exception ignored) {
        }
        return fallback;
    }

    public boolean isLobbyWorld(ServerWorld world) {
        ServerWorld lobby = getLobbyWorld();
        return lobby != null && lobby == world;
    }

    public boolean isGameWorld(ServerWorld world) {
        ServerWorld game = getGameWorld();
        return game != null && game == world;
    }

    public boolean isNetherWorld(ServerWorld world) {
        ServerWorld nether = getGameNetherWorld();
        return nether != null && nether == world;
    }

    public void configureBorder(double centerX, double centerZ, double size) {
        ServerWorld gameWorld = getGameWorld();
        if (gameWorld == null) return;

        WorldBorder border = gameWorld.getWorldBorder();
        border.setCenter(centerX, centerZ);
        border.setSize(size);
    }

    public void shrinkBorder(double targetSize, long durationSeconds) {
        ServerWorld gameWorld = getGameWorld();
        if (gameWorld == null) return;

        WorldBorder border = gameWorld.getWorldBorder();
        border.interpolateSize(border.getSize(), targetSize, durationSeconds * 1000L);
    }

    public void resetBorder() {
        ServerWorld gameWorld = getGameWorld();
        if (gameWorld == null) return;

        WorldBorder border = gameWorld.getWorldBorder();
        border.setCenter(0, 0);
        border.setSize(59999968.0);
    }

    public void purgeNetherPlayers() {
        ServerWorld nether = getGameNetherWorld();
        if (nether == null) return;

        for (ServerPlayerEntity player : nether.getPlayers()) {
            player.sendMessage(Text.literal("⛔ Вы не успели покинуть Нижний мир и погибли!").formatted(Formatting.RED, Formatting.BOLD), false);
            player.kill();
        }
    }
}
