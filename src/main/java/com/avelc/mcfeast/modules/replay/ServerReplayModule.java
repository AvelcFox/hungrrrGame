package com.avelc.mcfeast.modules.replay;

import com.avelc.mcfeast.config.ConfigManager;
import com.avelc.mcfeast.config.HungerGamesConfig;
import com.avelc.mcfeast.core.game.Game;
import com.avelc.mcfeast.core.module.GameModule;
import com.avelc.mcfeast.game.hg.HungerGamesGame;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.util.Date;

public class ServerReplayModule implements GameModule {
    private static final Logger LOGGER = LoggerFactory.getLogger("MCFeast-ServerReplay");
    private boolean enabled = true;
    private boolean modPresent = false;
    private String activeMasterName = null;

    @Override
    public String getId() {
        return "server_replay";
    }

    @Override
    public String getName() {
        return "ServerReplay Integration";
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }

    @Override
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isModPresent() {
        return modPresent;
    }

    @Override
    public void onServerStart(MinecraftServer server) {
        this.modPresent = FabricLoader.getInstance().isModLoaded("server-replay")
                || FabricLoader.getInstance().isModLoaded("serverreplay");

        if (this.modPresent) {
            LOGGER.info("ServerReplay mod detected! Configuring automatic match recording.");
            autoConfigureServerReplayJson();
        } else {
            LOGGER.info("ServerReplay mod not found in mods folder. Replay commands will run if available via server command dispatcher.");
        }
    }

    private void autoConfigureServerReplayJson() {
        HungerGamesConfig cfg = ConfigManager.getConfig();
        if (!cfg.autoConfigureServerReplay) return;

        Path srConfigFile = FabricLoader.getInstance().getConfigDir().resolve("server-replay.json");
        try {
            JsonObject json;
            if (Files.exists(srConfigFile)) {
                try (Reader reader = Files.newBufferedReader(srConfigFile)) {
                    json = JsonParser.parseReader(reader).getAsJsonObject();
                }
            } else {
                json = new JsonObject();
            }

            // Optimal competitive performance & voice settings
            boolean updated = false;
            if (!json.has("record_voice_chat") || !json.get("record_voice_chat").getAsBoolean()) {
                json.addProperty("record_voice_chat", true);
                updated = true;
            }
            if (!json.has("ignore_light_updates") || !json.get("ignore_light_updates").getAsBoolean()) {
                json.addProperty("ignore_light_updates", true);
                updated = true;
            }
            if (!json.has("record_hotbar") || !json.get("record_hotbar").getAsBoolean()) {
                json.addProperty("record_hotbar", true);
                updated = true;
            }

            if (updated) {
                try (Writer writer = Files.newBufferedWriter(srConfigFile)) {
                    writer.write(json.toString());
                    LOGGER.info("Auto-configured server-replay.json for optimal voice chat and performance (record_voice_chat=true, ignore_light_updates=true, record_hotbar=true).");
                }
            }
        } catch (Exception e) {
            LOGGER.warn("Could not auto-configure server-replay.json: {}", e.getMessage());
        }
    }

    @Override
    public void onGameStart(Game game) {
        if (!enabled || !modPresent) {
            LOGGER.info("ServerReplay module skipped: ServerReplay mod is not installed on this server.");
            return;
        }

        MinecraftServer srv = game.getServer();
        if (srv == null) return;

        HungerGamesConfig cfg = ConfigManager.getConfig();
        String timestamp = new SimpleDateFormat("yyyyMMdd_HHmm").format(new Date());
        this.activeMasterName = cfg.replayMasterName + "_" + timestamp;

        String mode = cfg.replayMode != null ? cfg.replayMode.toUpperCase() : "ARENA_CHUNKS";
        LOGGER.info("Starting match recording via ServerReplay with mode: {}", mode);

        switch (mode) {
            case "ARENA_CHUNKS" -> startArenaChunksRecording(srv, game, activeMasterName);
            case "MASTER_CAMERA" -> startMasterCameraRecording(srv, cfg);
            case "HYBRID" -> {
                startArenaChunksRecording(srv, game, activeMasterName);
                executeServerCommand(srv, "replay start players @a");
            }
            case "ALL_PLAYERS" -> executeServerCommand(srv, "replay start players @a");
            default -> startArenaChunksRecording(srv, game, activeMasterName);
        }

        srv.getPlayerManager().broadcast(
                Text.literal(String.format("📹 [Replay] Запись матча началась! Режим: %s", mode))
                        .formatted(Formatting.DARK_PURPLE, Formatting.ITALIC),
                false
        );
    }

    @Override
    public void onGameStop(Game game) {
        if (!enabled || !modPresent) return;

        MinecraftServer srv = game.getServer();
        if (srv == null) return;

        HungerGamesConfig cfg = ConfigManager.getConfig();
        String mode = cfg.replayMode != null ? cfg.replayMode.toUpperCase() : "ARENA_CHUNKS";
        LOGGER.info("Stopping match recording via ServerReplay...");

        switch (mode) {
            case "ARENA_CHUNKS" -> stopArenaChunksRecording(srv, activeMasterName);
            case "MASTER_CAMERA" -> stopMasterCameraRecording(srv, cfg);
            case "HYBRID" -> {
                stopArenaChunksRecording(srv, activeMasterName);
                executeServerCommand(srv, "replay stop players @a true");
            }
            case "ALL_PLAYERS" -> executeServerCommand(srv, "replay stop players @a true");
            default -> stopArenaChunksRecording(srv, activeMasterName);
        }

        srv.getPlayerManager().broadcast(
                Text.literal("💾 [Replay] Запись матча успешно сохранена.")
                        .formatted(Formatting.DARK_PURPLE, Formatting.ITALIC),
                false
        );
        activeMasterName = null;
    }

    private void startArenaChunksRecording(MinecraftServer srv, Game game, String recordingName) {
        HungerGamesConfig cfg = ConfigManager.getConfig();
        double radius = (game instanceof HungerGamesGame hg) ? (hg.getConfig().startSize / 2.0) : 500.0;
        double cx = cfg.centerX;
        double cz = cfg.centerZ;

        int fromChunkX = (int) Math.floor((cx - radius) / 16.0);
        int fromChunkZ = (int) Math.floor((cz - radius) / 16.0);
        int toChunkX = (int) Math.ceil((cx + radius) / 16.0);
        int toChunkZ = (int) Math.ceil((cz + radius) / 16.0);

        String dim = cfg.gameDimension != null ? cfg.gameDimension : "minecraft:overworld";
        String cmd = String.format("replay start chunks from %d %d to %d %d in %s named %s",
                fromChunkX, fromChunkZ, toChunkX, toChunkZ, dim, recordingName);
        LOGGER.info("Executing unified chunk replay command: /{}", cmd);
        executeServerCommand(srv, cmd);
    }

    private void stopArenaChunksRecording(MinecraftServer srv, String recordingName) {
        String name = recordingName != null ? recordingName : "Feast_Match";
        String cmd = String.format("replay stop chunks %s true", name);
        LOGGER.info("Stopping chunk replay: /{}", cmd);
        executeServerCommand(srv, cmd);
    }

    private void startMasterCameraRecording(MinecraftServer srv, HungerGamesConfig cfg) {
        String bot = cfg.cameraBotName;
        int cx = (int) cfg.centerX;
        int cy = cfg.cameraBotY;
        int cz = (int) cfg.centerZ;

        String dim = cfg.gameDimension != null ? cfg.gameDimension : "minecraft:overworld";
        // Spawn fake spectator camera (supports Carpet or standard player bot command)
        executeServerCommand(srv, String.format("player %s spawn at %d %d %d in %s", bot, cx, cy, cz, dim));
        executeServerCommand(srv, String.format("gamemode spectator %s", bot));
        executeServerCommand(srv, String.format("replay start players %s", bot));
    }

    private void stopMasterCameraRecording(MinecraftServer srv, HungerGamesConfig cfg) {
        String bot = cfg.cameraBotName;
        executeServerCommand(srv, String.format("replay stop players %s true", bot));
        executeServerCommand(srv, String.format("player %s kill", bot));
    }

    private void executeServerCommand(MinecraftServer srv, String command) {
        try {
            ServerCommandSource source = srv.getCommandSource();
            srv.getCommandManager().executeWithPrefix(source, command);
        } catch (Exception e) {
            LOGGER.warn("Failed to execute ServerReplay command '{}': {}", command, e.getMessage());
        }
    }
}
