package com.avelc.mcfeast.core.arena;

import com.avelc.mcfeast.config.ConfigManager;
import com.avelc.mcfeast.config.HungerGamesConfig;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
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
    public static final RegistryKey<World> LOBBY_WORLD_KEY = RegistryKey.of(
            RegistryKeys.WORLD,
            Identifier.of("mcfeast", "lobby")
    );

    private final MinecraftServer server;

    public ArenaManager(MinecraftServer server) {
        this.server = server;
    }

    public ServerWorld getLobbyWorld() {
        if (server == null) return null;
        ServerWorld world = server.getWorld(LOBBY_WORLD_KEY);
        if (world != null) {
            return world;
        }
        HungerGamesConfig cfg = ConfigManager.getConfig();
        String dim = cfg.lobbyDimension != null ? cfg.lobbyDimension : "mcfeast:lobby";
        return resolveWorld(dim, server.getOverworld());
    }

    public ServerWorld getGameWorld() {
        if (server == null) return null;
        HungerGamesConfig cfg = ConfigManager.getConfig();
        String dim = cfg.gameDimension != null ? cfg.gameDimension : "minecraft:overworld";
        return resolveWorld(dim, server.getOverworld());
    }

    public ServerWorld getGameNetherWorld() {
        if (server == null) return null;
        HungerGamesConfig cfg = ConfigManager.getConfig();
        String dim = cfg.gameNetherDimension != null ? cfg.gameNetherDimension : "minecraft:the_nether";
        ServerWorld fallback = server.getWorld(World.NETHER);
        return resolveWorld(dim, fallback != null ? fallback : server.getOverworld());
    }

    private ServerWorld resolveWorld(String dimensionId, ServerWorld fallback) {
        if (server == null) return null;
        try {
            Identifier id = Identifier.tryParse(dimensionId);
            if (id != null) {
                RegistryKey<World> key = RegistryKey.of(RegistryKeys.WORLD, id);
                ServerWorld world = server.getWorld(key);
                if (world != null) {
                    return world;
                }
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

    public void tickLobbyUpkeep() {
        ServerWorld lobby = getLobbyWorld();
        if (lobby != null) {
            lobby.setTimeOfDay(6000);
            if (lobby.isRaining() || lobby.isThundering()) {
                lobby.setWeather(0, 0, false, false);
            }
        }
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

    public void tickNetherToxicity(int secondsSinceClosed) {
        ServerWorld nether = getGameNetherWorld();
        if (nether == null) return;

        for (ServerPlayerEntity player : nether.getPlayers()) {
            if (player.isSpectator() || player.isCreative()) continue;

            if (secondsSinceClosed < 30) {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 60, 0, false, true, true));
                player.sendMessage(Text.literal("☣ Воздух Ада становится токсичным! Вход закрыт, бегите к порталу выхода!").formatted(Formatting.RED), true);
            } else if (secondsSinceClosed < 60) {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 60, 1, false, true, true));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.HUNGER, 60, 1, false, false, true));
                player.sendMessage(Text.literal("☣ Концентрация яда в Аду нарастает! Ищите портал выхода!").formatted(Formatting.DARK_RED, Formatting.BOLD), true);
            } else {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 60, 1, false, true, true));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 0, false, false, true));
                player.damage(player.getServerWorld().getDamageSources().magic(), 1.0f);
                player.sendMessage(Text.literal("☣ Смертельная токсичность Ада! Немедленно покиньте измерение!").formatted(Formatting.DARK_RED, Formatting.BOLD), true);
            }
        }
    }
}
